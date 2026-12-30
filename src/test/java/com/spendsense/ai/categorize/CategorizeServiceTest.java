package com.spendsense.ai.categorize;

import com.spendsense.ai.config.AiProperties;
import com.spendsense.ai.config.AiRateLimiter;
import com.spendsense.ai.prompt.PromptLoader;
import com.spendsense.finance.CategoryDtos.CategoryResponse;
import com.spendsense.finance.CategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CategorizeServiceTest {

    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-01-23T06:00:00Z"), ZoneOffset.UTC);

    @Test
    void usesLlmSuggestionWhenCategoryExistsForUser() {
        ChatModel model = p -> new ChatResponse(List.of(new Generation(new AssistantMessage(
                """
                {"category": "Food", "confidence": 0.96, "reason": "Swiggy food delivery"}
                """))));

        CategorySuggestion res = buildService(model).suggest(1L, "biryani order", "Swiggy");
        assertThat(res.category()).isEqualTo("Food");
        assertThat(res.source()).isEqualTo("LLM");
    }

    @Test
    void fallsBackToRulesWhenLlmReturnsUnknownCategoryOrThrows() {
        ChatModel unknownCatModel = p -> new ChatResponse(List.of(new Generation(new AssistantMessage(
                """
                {"category": "Crypto", "confidence": 0.99, "reason": "Hallucinated"}
                """))));
        CategorySuggestion fromUnknown = buildService(unknownCatModel).suggest(1L, "Delhi Metro recharge", null);
        assertThat(fromUnknown.category()).isEqualTo("Transport");
        assertThat(fromUnknown.source()).isEqualTo("RULES_FALLBACK");

        ChatModel failingModel = p -> { throw new RuntimeException("Provider timeout"); };
        CategorySuggestion fromTimeout = buildService(failingModel).suggest(1L, "dinner at cafe", "Zomato");
        assertThat(fromTimeout.category()).isEqualTo("Food");
        assertThat(fromTimeout.source()).isEqualTo("RULES_FALLBACK");
    }

    private CategorizeService buildService(ChatModel model) {
        CategoryService categoryService = mock(CategoryService.class);
        when(categoryService.listForUser(1L)).thenReturn(List.of(
                new CategoryResponse(1L, "Food", "#F97316", "utensils", true),
                new CategoryResponse(2L, "Transport", "#0EA5E9", "car", true),
                new CategoryResponse(3L, "Other", "#64748B", "tag", true)
        ));
        AiProperties props = new AiProperties(Duration.ofSeconds(10), 0, 10, 20, null, null, null, null);
        return new CategorizeService(
                ChatClient.builder(model).build(),
                new PromptLoader(),
                new AiRateLimiter(props, fixedClock),
                categoryService,
                new RuleBasedCategorizer(),
                props
        );
    }
}
