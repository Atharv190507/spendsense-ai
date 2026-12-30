package com.spendsense.ai.chat;

import com.spendsense.ai.chat.ChatDtos.ChatMessageResponse;
import com.spendsense.ai.chat.ChatDtos.ChatRequest;
import com.spendsense.ai.chat.ChatDtos.ChatSessionResponse;
import com.spendsense.auth.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ai/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/sessions")
    public List<ChatSessionResponse> listSessions(@AuthenticationPrincipal AuthenticatedUser user) {
        return chatService.listSessions(user.id());
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public List<ChatMessageResponse> listMessages(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID sessionId) {
        return chatService.listMessages(user.id(), sessionId);
    }

    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<Void> deleteSession(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID sessionId) {
        chatService.deleteSession(user.id(), sessionId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chat(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ChatRequest request) {
        return chatService.streamChat(user.id(), request.sessionId(), request.message());
    }
}
