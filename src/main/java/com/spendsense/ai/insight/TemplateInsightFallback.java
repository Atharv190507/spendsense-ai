package com.spendsense.ai.insight;

import com.spendsense.analytics.AnalyticsDtos.AnomalyFlag;
import com.spendsense.analytics.AnalyticsDtos.CategorySpend;
import com.spendsense.analytics.AnalyticsDtos.MonthlySummary;
import com.spendsense.finance.BudgetDtos.BudgetStatusResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class TemplateInsightFallback {

    private static final Locale INDIA = Locale.of("en", "IN");

    public String render(MonthlySummary summary) {
        List<String> bullets = new ArrayList<>();
        bullets.add("• **Cash flow (" + summary.period() + "):** Income " + inr(summary.totalIncome())
                + ", spent " + inr(summary.totalExpense())
                + ", net savings " + inr(summary.netSavings())
                + " (" + summary.savingsRatePct().toPlainString() + "% savings rate).");

        if (summary.previousMonthExpense().compareTo(BigDecimal.ZERO) > 0) {
            String dir = summary.expenseDelta().signum() >= 0 ? "up" : "down";
            bullets.add("• **Month-over-month:** Total spend is " + dir + " " + inr(summary.expenseDelta().abs())
                    + " compared with last month (" + inr(summary.previousMonthExpense()) + ").");
        } else {
            bullets.add("• **Month-over-month:** No prior-month expense baseline is recorded yet.");
        }

        if (!summary.topCategories().isEmpty()) {
            CategorySpend top = summary.topCategories().get(0);
            bullets.add("• **Top category:** " + top.categoryName() + " at " + inr(top.total())
                    + " (" + top.sharePct().toPlainString() + "% of spending).");
        }

        if (!summary.anomalies().isEmpty()) {
            AnomalyFlag flag = summary.anomalies().get(0);
            bullets.add("• **Anomaly alert:** " + flag.categoryName() + " is " + flag.ratio().toPlainString()
                    + "× its 3-month average (" + inr(flag.currentSpend()) + " vs " + inr(flag.threeMonthAverage()) + ").");
        }

        summary.budgets().stream()
                .filter(b -> !"OK".equals(b.status()))
                .findFirst()
                .ifPresent((BudgetStatusResponse b) -> bullets.add(
                        "• **Budget watch:** " + b.categoryName() + " is at " + b.percentUsed().toPlainString()
                                + "% of your " + inr(b.limitAmount()) + " limit (" + b.status() + ")."));

        bullets.add("• *Note: Generated using the offline template fallback because the AI provider is temporarily unavailable.*");
        return String.join("\n", bullets);
    }

    private String inr(BigDecimal amount) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(INDIA);
        return nf.format(amount == null ? BigDecimal.ZERO : amount);
    }
}
