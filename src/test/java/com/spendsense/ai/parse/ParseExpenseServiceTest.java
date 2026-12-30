package com.spendsense.ai.parse;

import com.spendsense.ai.config.AiConfig.ActiveAiModel;
import com.spendsense.ai.config.AiProperties;
import com.spendsense.ai.config.AiRateLimiter;
import com.spendsense.ai.prompt.PromptLoader;
import com.spendsense.common.ApiException;
import com.spendsense.finance.CategoryDtos.CategoryResponse;
import com.spendsense.finance.CategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ParseExpenseServiceTest {

    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-01-23T06:00:00Z"), ZoneOffset.UTC);

    @Test
    void parsesValidNaturalLanguageDraftAndWrapsInputInDelimiters() {
        AtomicReference<String> capturedUserPrompt = new AtomicReference<>();
        ChatModel stubModel = prompt -> {
            capturedUserPrompt.set(prompt.getContents());
            String json = """
                    {"amount": 850, "category": "Food", "date": "2026-01-22", "merchant": null, "note": "dinner with Rahul", "valid": true}
                    """;
            return new ChatResponse(List.of(new Generation(new AssistantMessage(json))));
        };

        ParseExpenseService service = buildService(stubModel);
        ExpenseDraft draft = service.parse(1L, "₹850 dinner with Rahul yesterday");

        assertThat(draft.valid()).isTrue();
        assertThat(draft.amount()).isEqualByComparingTo("850.00");
        assertThat(draft.currency()).isEqualTo("INR");
        assertThat(draft.category()).isEqualTo("Food");
        assertThat(draft.date()).isEqualTo(LocalDate.of(2026, 1, 22));
        assertThat(draft.promptVersion()).isEqualTo("parse-expense-v1");
        assertThat(capturedUserPrompt.get()).contains("<USER_INPUT>").contains("</USER_INPUT>");
    }

    /** Review Focus #5: invalid amounts, far-future dates, and malformed JSON become 422. */
    @Test
    void rejectsNegativeAmountFutureDateAndMalformedJsonWith422() {
        String[] badOutputs = {
                """
                {"amount": -100, "category": "Food", "date": "2026-01-22", "merchant": null, "note": "bad", "valid": true}
                """,
                """
                {"amount": 500, "category": "Food", "date": "2026-02-15", "merchant": null, "note": "future", "valid": true}
                """,
                "NOT VALID JSON AT ALL"
        };

        for (String output : badOutputs) {
            ChatModel badModel = (Prompt p) -> new ChatResponse(List.of(new Generation(new AssistantMessage(output))));
            ParseExpenseService service = buildService(badModel);
            assertThatThrownBy(() -> service.parse(1L, "bad input"))
                    .isInstanceOf(ApiException.class)
                    .extracting(e -> ((ApiException) e).getStatus())
                    .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        }
    }

    private ParseExpenseService buildService(ChatModel model) {
        CategoryService categoryService = mock(CategoryService.class);
        when(categoryService.listForUser(1L)).thenReturn(List.of(
                new CategoryResponse(1L, "Food", "#F97316", "utensils", true),
                new CategoryResponse(2L, "Transport", "#0EA5E9", "car", true),
                new CategoryResponse(3L, "Other", "#64748B", "tag", true)
        ));
        AiProperties props = new AiProperties(Duration.ofSeconds(10), 0, 10, 20, null, null, null, null);
        return new ParseExpenseService(
                ChatClient.builder(model).build(),
                new PromptLoader(),
                new AiRateLimiter(props, fixedClock),
                categoryService,
                props,
                new ActiveAiModel("stub", "stub-model"),
                fixedClock
        );
    }
}
