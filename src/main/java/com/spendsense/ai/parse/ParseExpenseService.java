package com.spendsense.ai.parse;

import com.spendsense.ai.config.AiConfig.ActiveAiModel;
import com.spendsense.ai.config.AiProperties;
import com.spendsense.ai.config.AiRateLimiter;
import com.spendsense.ai.parse.ExpenseDraft.RawParsedExpense;
import com.spendsense.ai.prompt.PromptLoader;
import com.spendsense.common.ApiException;
import com.spendsense.common.MoneyUtils;
import com.spendsense.finance.CategoryDtos.CategoryResponse;
import com.spendsense.finance.CategoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ParseExpenseService {

    private static final Logger log = LoggerFactory.getLogger(ParseExpenseService.class);
    private static final String UNPARSEABLE_MSG = "Couldn't understand — try '₹500 groceries today'";

    private final ChatClient chatClient;
    private final PromptLoader promptLoader;
    private final AiRateLimiter rateLimiter;
    private final CategoryService categoryService;
    private final AiProperties aiProperties;
    private final ActiveAiModel activeAiModel;
    private final Clock clock;

    public ParseExpenseService(
            ChatClient chatClient,
            PromptLoader promptLoader,
            AiRateLimiter rateLimiter,
            CategoryService categoryService,
            AiProperties aiProperties,
            ActiveAiModel activeAiModel,
            Clock clock) {
        this.chatClient = chatClient;
        this.promptLoader = promptLoader;
        this.rateLimiter = rateLimiter;
        this.categoryService = categoryService;
        this.aiProperties = aiProperties;
        this.activeAiModel = activeAiModel;
        this.clock = clock;
    }

    public ExpenseDraft parse(Long userId, String inputText) {
        if (inputText == null || inputText.isBlank()) {
            throw ApiException.unprocessable(UNPARSEABLE_MSG);
        }
        rateLimiter.checkAndConsume(userId);

        List<String> userCategories = categoryService.listForUser(userId).stream()
                .map(CategoryResponse::name)
                .toList();
        if (userCategories.isEmpty()) {
            userCategories = List.of("Other");
        }

        LocalDate todayIst = LocalDate.now(clock.withZone(MoneyUtils.IST_ZONE));
        String systemPrompt = promptLoader.load(aiProperties.parsePromptVersion());
        String userPrompt = buildUserPrompt(inputText.trim(), userCategories, todayIst);

        RawParsedExpense raw = invokeWithRetry(systemPrompt, userPrompt);
        return validateAndBuildDraft(raw, userCategories, todayIst);
    }

    static String buildUserPrompt(String inputText, List<String> categories, LocalDate today) {
        return "TODAY=" + today + "\n"
                + "AVAILABLE_CATEGORIES=" + String.join(", ", categories) + "\n"
                + "<USER_INPUT>\n" + inputText + "\n</USER_INPUT>";
    }

    private RawParsedExpense invokeWithRetry(String systemPrompt, String userPrompt) {
        RuntimeException lastError = null;
        int attempts = 1 + Math.max(0, aiProperties.maxRetries());
        for (int i = 0; i < attempts; i++) {
            try {
                return chatClient.prompt()
                        .system(systemPrompt)
                        .user(userPrompt)
                        .call()
                        .entity(RawParsedExpense.class);
            } catch (RuntimeException ex) {
                lastError = ex;
                log.warn("NL expense parse attempt {} failed: {}", i + 1, ex.getClass().getSimpleName());
            }
        }
        throw ApiException.unprocessable(UNPARSEABLE_MSG + " (AI parser is temporarily unavailable: "
                + (lastError != null ? lastError.getClass().getSimpleName() : "unknown") + ")");
    }

    private ExpenseDraft validateAndBuildDraft(
            RawParsedExpense raw,
            List<String> userCategories,
            LocalDate todayIst) {
        if (raw == null || !raw.valid() || raw.amount() == null || raw.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.unprocessable(UNPARSEABLE_MSG);
        }
        LocalDate date = raw.date() != null ? raw.date() : todayIst;
        if (date.isAfter(todayIst.plusDays(1))) {
            throw ApiException.unprocessable("Parsed date is in the future. Please enter it manually.");
        }
        String matchedCategory = matchCategory(raw.category(), userCategories);
        return new ExpenseDraft(
                MoneyUtils.normalize(raw.amount()),
                MoneyUtils.CURRENCY_INR,
                matchedCategory,
                date,
                trimOrNull(raw.merchant()),
                trimOrNull(raw.note()),
                true,
                aiProperties.parsePromptVersion(),
                activeAiModel.modelName()
        );
    }

    private String matchCategory(String candidate, List<String> userCategories) {
        if (candidate != null && !candidate.isBlank()) {
            Optional<String> exact = userCategories.stream()
                    .filter(c -> c.equalsIgnoreCase(candidate.trim()))
                    .findFirst();
            if (exact.isPresent()) {
                return exact.get();
            }
        }
        return userCategories.stream()
                .filter(c -> c.equalsIgnoreCase("Other"))
                .findFirst()
                .orElse(userCategories.get(0));
    }

    private String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
