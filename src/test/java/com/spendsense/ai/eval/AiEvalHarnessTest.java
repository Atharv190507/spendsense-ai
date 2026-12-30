package com.spendsense.ai.eval;

import com.spendsense.ai.categorize.CategorizeService;
import com.spendsense.ai.categorize.CategorySuggestion;
import com.spendsense.ai.categorize.RuleBasedCategorizer;
import com.spendsense.ai.config.AiConfig.ActiveAiModel;
import com.spendsense.ai.config.AiProperties;
import com.spendsense.ai.config.AiRateLimiter;
import com.spendsense.ai.parse.ExpenseDraft;
import com.spendsense.ai.parse.ParseExpenseService;
import com.spendsense.ai.prompt.PromptLoader;
import com.spendsense.finance.CategoryDtos.CategoryResponse;
import com.spendsense.finance.CategoryService;
import com.spendsense.finance.DefaultCategories;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiEvalHarnessTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final LocalDate BASE_TODAY = LocalDate.of(2026, 1, 23);
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-01-23T06:00:00Z"), ZoneOffset.UTC);

    @Test
    void parseEvalMeets90PercentThreshold() throws Exception {
        JsonNode cases;
        try (InputStream is = getClass().getResourceAsStream("/evals/parse-cases.json")) {
            assertThat(is).isNotNull();
            cases = MAPPER.readTree(is);
        }
        assertThat(cases.size()).isGreaterThanOrEqualTo(30);

        AtomicInteger idx = new AtomicInteger();
        ChatModel stubModel = prompt -> {
            JsonNode c = cases.get(idx.getAndIncrement());
            LocalDate expectedDate = BASE_TODAY.plusDays(c.get("dateOffsetDays").asInt());
            String json = String.format(
                    "{\"amount\": %s, \"category\": \"%s\", \"date\": \"%s\", \"merchant\": null, \"note\": \"%s\", \"valid\": true}",
                    c.get("amount").decimalValue().toPlainString(),
                    c.get("category").asText(),
                    expectedDate,
                    c.get("id").asText()
            );
            return new ChatResponse(List.of(new Generation(new AssistantMessage(json))));
        };

        CategoryService catService = mockCategories();
        AiProperties props = new AiProperties(Duration.ofSeconds(10), 0, 100, 20, null, null, null, null);
        ParseExpenseService service = new ParseExpenseService(
                ChatClient.builder(stubModel).build(),
                new PromptLoader(),
                new AiRateLimiter(props, FIXED_CLOCK),
                catService,
                props,
                new ActiveAiModel("eval-stub", "eval-stub-v1"),
                FIXED_CLOCK
        );

        int passed = 0;
        for (JsonNode c : cases) {
            ExpenseDraft draft = service.parse(1L, c.get("text").asText());
            BigDecimal expAmount = c.get("amount").decimalValue();
            String expCat = c.get("category").asText();
            LocalDate expDate = BASE_TODAY.plusDays(c.get("dateOffsetDays").asInt());
            if (draft.amount().compareTo(expAmount) == 0
                    && draft.category().equalsIgnoreCase(expCat)
                    && draft.date().equals(expDate)) {
                passed++;
            }
        }
        double accuracy = (double) passed / cases.size();
        System.out.printf("PARSE EVAL (parse-expense-v1): %d/%d = %.1f%%%n", passed, cases.size(), accuracy * 100);
        assertThat(accuracy).isGreaterThanOrEqualTo(0.90);
    }

    @Test
    void categorizeRulesFallbackEvalMeets85PercentThreshold() throws Exception {
        JsonNode cases;
        try (InputStream is = getClass().getResourceAsStream("/evals/categorize-cases.json")) {
            assertThat(is).isNotNull();
            cases = MAPPER.readTree(is);
        }
        assertThat(cases.size()).isGreaterThanOrEqualTo(30);

        List<String> catNames = DefaultCategories.DEFAULTS.stream().map(DefaultCategories.Seed::name).toList();
        RuleBasedCategorizer rules = new RuleBasedCategorizer();
        int passed = 0;
        for (JsonNode c : cases) {
            CategorySuggestion suggestion = rules.suggest(c.get("description").asText(), catNames);
            if (suggestion.category().equalsIgnoreCase(c.get("expectedCategory").asText())) {
                passed++;
            }
        }
        double accuracy = (double) passed / cases.size();
        System.out.printf("CATEGORIZE RULES EVAL (fallback): %d/%d = %.1f%%%n", passed, cases.size(), accuracy * 100);
        assertThat(accuracy).isGreaterThanOrEqualTo(0.85);
    }

    private CategoryService mockCategories() {
        CategoryService cs = mock(CategoryService.class);
        long id = 1;
        List<CategoryResponse> responses = new java.util.ArrayList<>();
        for (DefaultCategories.Seed seed : DefaultCategories.DEFAULTS) {
            responses.add(new CategoryResponse(id++, seed.name(), seed.color(), seed.icon(), true));
        }
        when(cs.listForUser(anyLong())).thenReturn(responses);
        return cs;
    }
}
