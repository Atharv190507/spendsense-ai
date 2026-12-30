package com.spendsense.ai.insight;

import com.spendsense.ai.config.AiConfig.ActiveAiModel;
import com.spendsense.ai.config.AiProperties;
import com.spendsense.ai.config.AiRateLimiter;
import com.spendsense.ai.insight.InsightDtos.InsightResponse;
import com.spendsense.ai.prompt.PromptLoader;
import com.spendsense.analytics.AnalyticsDtos.CategorySpend;
import com.spendsense.analytics.AnalyticsDtos.MonthlySummary;
import com.spendsense.analytics.AnalyticsService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InsightServiceTest {

    private final YearMonth jan = YearMonth.of(2026, 1);
    private final MonthlySummary sampleSummary = new MonthlySummary(
            "2026-01",
            new BigDecimal("68000.00"),
            new BigDecimal("46200.00"),
            new BigDecimal("21800.00"),
            new BigDecimal("32.06"),
            new BigDecimal("44100.00"),
            new BigDecimal("2100.00"),
            new BigDecimal("30.00"),
            List.of(new CategorySpend(1L, "Food", "#F97316", new BigDecimal("17500.00"),
                    new BigDecimal("37.88"), new BigDecimal("15400.00"), new BigDecimal("2100.00"))),
            List.of(),
            List.of()
    );

    @Test
    void returnsCachedInsightWithoutCallingLlmAndProtectsCacheOnRegenerateFailure() {
        AtomicInteger llmCalls = new AtomicInteger();
        AiInsightRepository repo = mock(AiInsightRepository.class);
        AnalyticsService analytics = mock(AnalyticsService.class);
        when(analytics.getMonthlySummary(1L, jan)).thenReturn(sampleSummary);

        AiInsight cached = new AiInsight(1L, "2026-01", "• Food is 37.88% of spend.", "insights-v1", "gpt-4o-mini", false);
        when(repo.findByUserIdAndPeriod(1L, "2026-01")).thenReturn(Optional.of(cached));

        ChatModel failingModel = p -> {
            llmCalls.incrementAndGet();
            throw new RuntimeException("Provider down");
        };
        InsightService service = buildService(repo, analytics, failingModel);

        InsightResponse fromCache = service.getOrGenerate(1L, jan);
        assertThat(fromCache.cached()).isTrue();
        assertThat(llmCalls.get()).isZero();

        // Regenerate failure preserves existing valid cached report instead of clobbering it
        InsightResponse afterFailRegen = service.regenerate(1L, jan);
        assertThat(afterFailRegen.cached()).isTrue();
        assertThat(afterFailRegen.fallback()).isFalse();
        assertThat(afterFailRegen.content()).isEqualTo("• Food is 37.88% of spend.");
    }

    @Test
    void fallsBackToTemplateWhenNoCacheAndLlmFails() {
        AiInsightRepository repo = mock(AiInsightRepository.class);
        AnalyticsService analytics = mock(AnalyticsService.class);
        when(analytics.getMonthlySummary(1L, jan)).thenReturn(sampleSummary);
        when(repo.findByUserIdAndPeriod(1L, "2026-01")).thenReturn(Optional.empty());

        ChatModel failingModel = p -> { throw new RuntimeException("Timeout"); };
        InsightResponse res = buildService(repo, analytics, failingModel).getOrGenerate(1L, jan);

        assertThat(res.fallback()).isTrue();
        assertThat(res.model()).isEqualTo("template-fallback");
        assertThat(res.content()).contains("32.06%").contains("Food");
    }

    @Test
    void aggregatesBlockContainsNoRawNotesAndGeneratesAndPersistsReport() {
        AiInsightRepository repo = mock(AiInsightRepository.class);
        AnalyticsService analytics = mock(AnalyticsService.class);
        when(analytics.getMonthlySummary(1L, jan)).thenReturn(sampleSummary);
        when(repo.findByUserIdAndPeriod(1L, "2026-01")).thenReturn(Optional.empty());
        when(repo.save(any(AiInsight.class))).thenAnswer(inv -> inv.getArgument(0));

        ChatModel okModel = p -> new ChatResponse(List.of(new Generation(new AssistantMessage("• Grounded summary."))));
        InsightResponse res = buildService(repo, analytics, okModel).getOrGenerate(1L, jan);

        assertThat(res.cached()).isFalse();
        assertThat(res.fallback()).isFalse();
        assertThat(res.promptVersion()).isEqualTo("insights-v1");
        assertThat(InsightService.formatAggregatesOnly(sampleSummary)).doesNotContain("note:");
    }

    private InsightService buildService(AiInsightRepository repo, AnalyticsService analytics, ChatModel model) {
        AiProperties props = new AiProperties(Duration.ofSeconds(10), 0, 10, 20, null, null, null, null);
        return new InsightService(
                repo,
                analytics,
                ChatClient.builder(model).build(),
                new PromptLoader(),
                new AiRateLimiter(props, Clock.fixed(Instant.parse("2026-01-23T06:00:00Z"), ZoneOffset.UTC)),
                new TemplateInsightFallback(),
                props,
                new ActiveAiModel("stub", "stub-model")
        );
    }
}
