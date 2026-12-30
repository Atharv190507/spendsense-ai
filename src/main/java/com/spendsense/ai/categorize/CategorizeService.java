package com.spendsense.ai.categorize;

import com.spendsense.ai.categorize.CategorySuggestion.RawCategorySuggestion;
import com.spendsense.ai.config.AiProperties;
import com.spendsense.ai.config.AiRateLimiter;
import com.spendsense.ai.prompt.PromptLoader;
import com.spendsense.finance.CategoryDtos.CategoryResponse;
import com.spendsense.finance.CategoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CategorizeService {

    private static final Logger log = LoggerFactory.getLogger(CategorizeService.class);

    private final ChatClient chatClient;
    private final PromptLoader promptLoader;
    private final AiRateLimiter rateLimiter;
    private final CategoryService categoryService;
    private final RuleBasedCategorizer ruleBasedCategorizer;
    private final AiProperties aiProperties;

    public CategorizeService(
            ChatClient chatClient,
            PromptLoader promptLoader,
            AiRateLimiter rateLimiter,
            CategoryService categoryService,
            RuleBasedCategorizer ruleBasedCategorizer,
            AiProperties aiProperties) {
        this.chatClient = chatClient;
        this.promptLoader = promptLoader;
        this.rateLimiter = rateLimiter;
        this.categoryService = categoryService;
        this.ruleBasedCategorizer = ruleBasedCategorizer;
        this.aiProperties = aiProperties;
    }

    public CategorySuggestion suggest(Long userId, String description, String merchant) {
        rateLimiter.checkAndConsume(userId);
        List<String> userCategories = categoryService.listForUser(userId).stream()
                .map(CategoryResponse::name)
                .toList();
        String combined = buildCombined(description, merchant);
        if (userCategories.isEmpty()) {
            return ruleBasedCategorizer.suggest(combined, List.of("Other"));
        }

        String systemPrompt = promptLoader.load(aiProperties.categorizePromptVersion());
        String userPrompt = "AVAILABLE_CATEGORIES=" + String.join(", ", userCategories) + "\n"
                + "<USER_INPUT>\n" + combined + "\n</USER_INPUT>";

        try {
            RawCategorySuggestion raw = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .call()
                    .entity(RawCategorySuggestion.class);
            if (raw != null && raw.category() != null) {
                Optional<String> matched = userCategories.stream()
                        .filter(c -> c.equalsIgnoreCase(raw.category().trim()))
                        .findFirst();
                if (matched.isPresent()) {
                    double conf = Math.max(0.0, Math.min(1.0, raw.confidence()));
                    String reason = (raw.reason() == null || raw.reason().isBlank())
                            ? "AI category match" : raw.reason().trim();
                    return new CategorySuggestion(matched.get(), "LLM", conf, reason);
                }
                log.info("LLM suggested unknown category '{}'; falling back to rules", raw.category());
            }
        } catch (RuntimeException ex) {
            log.warn("LLM categorization failed ({}); using rules fallback", ex.getClass().getSimpleName());
        }
        return ruleBasedCategorizer.suggest(combined, userCategories);
    }

    private String buildCombined(String description, String merchant) {
        String d = description == null ? "" : description.trim();
        String m = merchant == null ? "" : merchant.trim();
        if (!d.isEmpty() && !m.isEmpty()) return m + " — " + d;
        return !m.isEmpty() ? m : d;
    }
}
