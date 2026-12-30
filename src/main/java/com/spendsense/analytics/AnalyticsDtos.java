package com.spendsense.analytics;

import com.spendsense.finance.BudgetDtos.BudgetStatusResponse;

import java.math.BigDecimal;
import java.util.List;

public final class AnalyticsDtos {

    private AnalyticsDtos() {}

    public record CategorySpend(
            Long categoryId,
            String categoryName,
            String categoryColor,
            BigDecimal total,
            BigDecimal sharePct,
            BigDecimal previousMonthTotal,
            BigDecimal delta
    ) {}

    public record AnomalyFlag(
            Long categoryId,
            String categoryName,
            BigDecimal currentSpend,
            BigDecimal threeMonthAverage,
            BigDecimal ratio
    ) {}

    public record TrendPoint(
            String period,
            String categoryName,
            BigDecimal total
    ) {}

    public record MerchantSpend(
            String merchant,
            BigDecimal total,
            long transactionCount
    ) {}

    public record CategorySpendDetail(
            String period,
            String categoryName,
            BigDecimal currentTotal,
            BigDecimal previousMonthTotal,
            BigDecimal delta,
            BigDecimal sharePct,
            List<MerchantSpend> topMerchants
    ) {}

    public record MonthlySummary(
            String period,
            BigDecimal totalIncome,
            BigDecimal totalExpense,
            BigDecimal netSavings,
            BigDecimal savingsRatePct,
            BigDecimal previousMonthExpense,
            BigDecimal expenseDelta,
            BigDecimal previousSavingsRatePct,
            List<CategorySpend> topCategories,
            List<AnomalyFlag> anomalies,
            List<BudgetStatusResponse> budgets
    ) {}
}
