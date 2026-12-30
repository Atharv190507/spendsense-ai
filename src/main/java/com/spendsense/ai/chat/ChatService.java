package com.spendsense.ai.chat;

import com.spendsense.ai.chat.ChatDtos.ChatMessageResponse;
import com.spendsense.ai.chat.ChatDtos.ChatSessionResponse;
import com.spendsense.ai.config.AiProperties;
import com.spendsense.ai.config.AiRateLimiter;
import com.spendsense.ai.prompt.PromptLoader;
import com.spendsense.analytics.AnalyticsService;
import com.spendsense.common.ApiException;
import com.spendsense.common.MoneyUtils;
import com.spendsense.finance.BudgetService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import tools.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private static final String TOOLS_DELIMITER = "||";

    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final AnalyticsService analyticsService;
    private final BudgetService budgetService;
    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final PromptLoader promptLoader;
    private final AiRateLimiter rateLimiter;
    private final AiProperties aiProperties;
    private final ObjectMapper objectMapper;

    public ChatService(
            ChatSessionRepository sessionRepository,
            ChatMessageRepository messageRepository,
            AnalyticsService analyticsService,
            BudgetService budgetService,
            ChatClient chatClient,
            ChatMemory chatMemory,
            PromptLoader promptLoader,
            AiRateLimiter rateLimiter,
            AiProperties aiProperties,
            ObjectMapper objectMapper) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.analyticsService = analyticsService;
        this.budgetService = budgetService;
        this.chatClient = chatClient;
        this.chatMemory = chatMemory;
        this.promptLoader = promptLoader;
        this.rateLimiter = rateLimiter;
        this.aiProperties = aiProperties;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<ChatSessionResponse> listSessions(Long userId) {
        return sessionRepository.findAllByUserIdOrderByUpdatedAtDesc(userId)
                .stream()
                .map(ChatSessionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> listMessages(Long userId, UUID sessionId) {
        requireOwnedSession(userId, sessionId);
        return messageRepository.findAllBySessionIdOrderByCreatedAtAscIdAsc(sessionId)
                .stream()
                .map(m -> new ChatMessageResponse(
                        m.getId(),
                        m.getRole(),
                        m.getContent(),
                        parseTools(m.getToolsUsed()),
                        m.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public void deleteSession(Long userId, UUID sessionId) {
        ChatSession session = requireOwnedSession(userId, sessionId);
        chatMemory.clear(conversationKey(userId, sessionId));
        sessionRepository.delete(session);
    }

    public Flux<ServerSentEvent<String>> streamChat(Long userId, UUID requestedSessionId, String userMessage) {
        // Validate ownership and enforce rate limit synchronously on the HTTP request thread
        ChatSession session = resolveOrCreateSession(userId, requestedSessionId, userMessage);
        rateLimiter.checkAndConsume(userId);
        messageRepository.save(new ChatMessage(session.getId(), "USER", userMessage.trim(), null));
        session.touch();
        sessionRepository.save(session);

        String conversationId = conversationKey(userId, session.getId());
        String systemPrompt = promptLoader.load(aiProperties.chatPromptVersion())
                + "\nTODAY=" + MoneyUtils.todayIst() + " (Asia/Kolkata).";

        AtomicReference<StringBuilder> fullReply = new AtomicReference<>(new StringBuilder());
        FinanceTools tools = new FinanceTools(userId, analyticsService, budgetService, null);

        ServerSentEvent<String> sessionEvent = sse("session", Map.of("sessionId", session.getId().toString()));

        Flux<ServerSentEvent<String>> tokenStream;
        try {
            tokenStream = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userMessage.trim())
                    .tools(tools)
                    .advisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                    .stream()
                    .content()
                    .map(chunk -> {
                        fullReply.get().append(chunk);
                        return sse("token", Map.of("text", chunk));
                    });
        } catch (RuntimeException ex) {
            log.warn("Chat stream setup failed for userId={}: {}", userId, ex.getClass().getSimpleName());
            return Flux.just(
                    sessionEvent,
                    sse("error", Map.of("message", "The AI assistant is temporarily unavailable. Your financial data is safe and accessible."))
            );
        }

        return Flux.concat(
                Flux.just(sessionEvent),
                tokenStream,
                Flux.defer(() -> {
                    List<String> used = tools.getToolsInvoked();
                    String serialized = used.isEmpty() ? null : String.join(TOOLS_DELIMITER, used);
                    String replyText = fullReply.get().toString().trim();
                    if (!replyText.isEmpty()) {
                        messageRepository.save(new ChatMessage(session.getId(), "ASSISTANT", replyText, serialized));
                        session.touch();
                        sessionRepository.save(session);
                    }
                    Flux<ServerSentEvent<String>> toolEvents = Flux.fromIterable(used)
                            .map(label -> sse("tool", Map.of("label", label)));
                    return Flux.concat(
                            toolEvents,
                            Flux.just(sse("done", Map.of("sessionId", session.getId().toString(), "toolsUsed", used)))
                    );
                })
        ).onErrorResume(ex -> {
            log.warn("Chat stream error for userId={}: {}", userId, ex.getClass().getSimpleName());
            return Flux.just(sse("error", Map.of(
                    "message", "Sorry, I couldn't finish that response. Please try again in a moment.")));
        });
    }

    static String conversationKey(Long userId, UUID sessionId) {
        return userId + ":" + sessionId;
    }

    private ChatSession resolveOrCreateSession(Long userId, UUID sessionId, String firstMessage) {
        if (sessionId == null) {
            return sessionRepository.save(new ChatSession(UUID.randomUUID(), userId, firstMessage));
        }
        return requireOwnedSession(userId, sessionId);
    }

    private ChatSession requireOwnedSession(Long userId, UUID sessionId) {
        return sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> ApiException.notFound("Chat session not found"));
    }

    private List<String> parseTools(String serialized) {
        if (serialized == null || serialized.isBlank()) {
            return List.of();
        }
        return Arrays.stream(serialized.split(java.util.regex.Pattern.quote(TOOLS_DELIMITER)))
                .filter(s -> !s.isBlank())
                .toList();
    }

    private ServerSentEvent<String> sse(String event, Object payload) {
        try {
            return ServerSentEvent.<String>builder()
                    .event(event)
                    .data(objectMapper.writeValueAsString(payload))
                    .build();
        } catch (RuntimeException ex) {
            return ServerSentEvent.<String>builder().event(event).data("{}").build();
        }
    }
}
