package com.spendsense.ai.insight;

import com.spendsense.ai.config.AiConfig.ActiveAiModel;
import com.spendsense.ai.config.AiProperties;
import com.spendsense.ai.config.AiRateLimiter;
import com.spendsense.ai.insight.InsightDtos.InsightResponse;
import com.spendsense.ai.prompt.PromptLoader;
import com.spendsense.analytics.AnalyticsDtos.AnomalyFlag;
import com.spendsense.analytics.AnalyticsDtos.CategorySpend;
import com.spendsense.analytics.AnalyticsDtos.MonthlySummary;
import com.spendsense.analytics.AnalyticsService;
import com.spendsense.finance.BudgetDtos.BudgetStatusResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.YearMonth;
import java.util.Optional;

@Service
public class InsightService {

    private static final Logger log = LoggerFactory.getLogger(InsightService.class);

    private final AiInsightRepository insightRepository;
    private final AnalyticsService analyticsService;
    private final ChatClient chatClient;
    private final PromptLoader promptLoader;
    private final AiRateLimiter rateLimiter;
    private final TemplateInsightFallback templateFallback;
    private final AiProperties aiProperties;
    private final ActiveAiModel activeAiModel;

    public InsightService(
            AiInsightRepository insightRepository,
            AnalyticsService analyticsService,
            ChatClient chatClient,
            PromptLoader promptLoader,
            AiRateLimiter rateLimiter,
            TemplateInsightFallback templateFallback,
            AiProperties aiProperties,
            ActiveAiModel activeAiModel) {
        this.insightRepository = insightRepository;
        this.analyticsService = analyticsService;
        this.chatClient = chatClient;
        this.promptLoader = promptLoader;
        this.rateLimiter = rateLimiter;
        this.templateFallback = templateFallback;
        this.aiProperties = aiProperties;
        this.activeAiModel = activeAiModel;
    }

    @Transactional
    public InsightResponse getOrGenerate(Long userId, YearMonth period) {
        MonthlySummary summary = analyticsService.getMonthlySummary(userId, period);
        Optional<AiInsight> existing = insightRepository.findByUserIdAndPeriod(userId, period.toString());
        if (existing.isPresent()) {
            return toResponse(existing.get(), true, summary);
        }
        return generateAndPersist(userId, period, summary, Optional.empty());
    }

    @Transactional
    public InsightResponse regenerate(Long userId, YearMonth period) {
        MonthlySummary summary = analyticsService.getMonthlySummary(userId, period);
        Optional<AiInsight> existing = insightRepository.findByUserIdAndPeriod(userId, period.toString());
        return generateAndPersist(userId, period, summary, existing);
    }

    private InsightResponse generateAndPersist(
            Long userId,
            YearMonth period,
            MonthlySummary summary,
            Optional<AiInsight> existing) {
        rateLimiter.checkAndConsume(userId);
        String promptVersion = aiProperties.insightsPromptVersion();
        String systemPrompt = promptLoader.load(promptVersion);
        String dataBlock = formatAggregatesOnly(summary);

        try {
            String generated = chatClient.prompt()
                    .system(systemPrompt)
                    .user("<DATA>\n" + dataBlock + "\n</DATA>")
                    .call()
                    .content();
            if (generated == null || generated.isBlank()) {
                throw new IllegalStateException("Empty LLM insight response");
            }
            AiInsight saved = existing
                    .map(row -> {
                        row.replace(generated.trim(), promptVersion, activeAiModel.modelName(), false);
                        return insightRepository.save(row);
                    })
                    .orElseGet(() -> insightRepository.save(new AiInsight(
                            userId, period.toString(), generated.trim(), promptVersion, activeAiModel.modelName(), false)));
            return toResponse(saved, false, summary);
        } catch (RuntimeException ex) {
            log.warn("AI insight generation failed ({}); applying fallback", ex.getClass().getSimpleName());
            // Never overwrite a valid cached AI report when regeneration fails
            if (existing.isPresent() && !existing.get().isFallback()) {
                return toResponse(existing.get(), true, summary);
            }
            String fallbackText = templateFallback.render(summary);
            return new InsightResponse(
                    period.toString(),
                    fallbackText,
                    promptVersion,
                    "template-fallback",
                    Instant.now(),
                    false,
                    true,
                    summary
            );
        }
    }

    /** Sends strictly pre-computed aggregates — zero raw transaction rows or expense notes (NFR-05). */
    static String formatAggregatesOnly(MonthlySummary s) {
        StringBuilder sb = new StringBuilder();
        sb.append("period: ").append(s.period()).append("\n");
        sb.append("currency: INR\n");
        sb.append("totalIncome: ").append(s.totalIncome().toPlainString()).append("\n");
        sb.append("totalExpense: ").append(s.totalExpense().toPlainString()).append("\n");
        sb.append("netSavings: ").append(s.netSavings().toPlainString()).append("\n");
        sb.append("savingsRatePct: ").append(s.savingsRatePct().toPlainString()).append("\n");
        sb.append("previousMonthExpense: ").append(s.previousMonthExpense().toPlainString()).append("\n");
        sb.append("expenseDeltaVsPrevMonth: ").append(s.expenseDelta().toPlainString()).append("\n");
        sb.append("previousSavingsRatePct: ").append(s.previousSavingsRatePct().toPlainString()).append("\n");
        sb.append("topCategories:\n");
        for (CategorySpend c : s.topCategories().stream().limit(5).toList()) {
            sb.append("  - ").append(c.categoryName())
                    .append(": total=").append(c.total().toPlainString())
                    .append(", sharePct=").append(c.sharePct().toPlainString())
                    .append(", prevMonth=").append(c.previousMonthTotal().toPlainString())
                    .append(", delta=").append(c.delta().toPlainString()).append("\n");
        }
        sb.append("anomalies:\n");
        for (AnomalyFlag a : s.anomalies()) {
            sb.append("  - ").append(a.categoryName())
                    .append(": current=").append(a.currentSpend().toPlainString())
                    .append(", threeMonthAvg=").append(a.threeMonthAverage().toPlainString())
                    .append(", ratio=").append(a.ratio().toPlainString()).append("x\n");
        }
        sb.append("budgets:\n");
        for (BudgetStatusResponse b : s.budgets()) {
            sb.append("  - ").append(b.categoryName())
                    .append(": spent=").append(b.spentAmount().toPlainString())
                    .append(", limit=").append(b.limitAmount().toPlainString())
                    .append(", percentUsed=").append(b.percentUsed().toPlainString())
                    .append(", status=").append(b.status()).append("\n");
        }
        return sb.toString();
    }

    private InsightResponse toResponse(AiInsight row, boolean cached, MonthlySummary summary) {
        return new InsightResponse(
                row.getPeriod(),
                row.getContent(),
                row.getPromptVersion(),
                row.getModel(),
                row.getGeneratedAt(),
                cached,
                row.isFallback(),
                summary
        );
    }
}
