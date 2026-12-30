package com.spendsense.ai.chat;

import com.spendsense.analytics.AnalyticsDtos.CategorySpendDetail;
import com.spendsense.analytics.AnalyticsDtos.MerchantSpend;
import com.spendsense.analytics.AnalyticsDtos.MonthlySummary;
import com.spendsense.analytics.AnalyticsDtos.TrendPoint;
import com.spendsense.analytics.AnalyticsService;
import com.spendsense.common.MoneyUtils;
import com.spendsense.finance.BudgetDtos.BudgetStatusResponse;
import com.spendsense.finance.BudgetService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Request-scoped @Tool container capturing the authenticated userId on the HTTP request thread.
 * No tool method accepts a userId parameter, preventing cross-user access even under prompt injection
 * or async SSE thread hops where SecurityContextHolder thread-locals may be absent.
 */
public class FinanceTools {

    private final Long userId;
    private final AnalyticsService analyticsService;
    private final BudgetService budgetService;
    private final Consumer<String> onToolInvoked;
    private final List<String> toolsInvoked = Collections.synchronizedList(new ArrayList<>());

    public FinanceTools(
            Long userId,
            AnalyticsService analyticsService,
            BudgetService budgetService,
            Consumer<String> onToolInvoked) {
        this.userId = userId;
        this.analyticsService = analyticsService;
        this.budgetService = budgetService;
        this.onToolInvoked = onToolInvoked;
    }

    @Tool(description = "Get the user's monthly financial summary (income, expense, savings rate, top categories, anomalies, budgets) in INR. Period format YYYY-MM; blank means current month.")
    public MonthlySummary getMonthlySummary(
            @ToolParam(description = "Month in YYYY-MM format, or empty for current month", required = false) String period) {
        YearMonth ym = parseSafePeriod(period);
        record("getMonthlySummary · " + ym);
        return analyticsService.getMonthlySummary(userId, ym);
    }

    @Tool(description = "Get spending details for one category (e.g. Food, Transport, Rent) in INR including month-over-month delta and top merchants.")
    public CategorySpendDetail getCategorySpend(
            @ToolParam(description = "Category name such as Food, Transport, Rent, Bills") String categoryName,
            @ToolParam(description = "Month in YYYY-MM format, or empty for current month", required = false) String period) {
        YearMonth ym = parseSafePeriod(period);
        record("getCategorySpend · " + categoryName + " · " + ym);
        return analyticsService.getCategorySpend(userId, categoryName, ym);
    }

    @Tool(description = "Get monthly category budget limits, actual spent, remaining balance, percent used, and alert status (OK, WARN_80, EXCEEDED_100).")
    public List<BudgetStatusResponse> getBudgetStatus(
            @ToolParam(description = "Month in YYYY-MM format, or empty for current month", required = false) String period) {
        YearMonth ym = parseSafePeriod(period);
        record("getBudgetStatus · " + ym);
        return budgetService.getBudgetStatuses(userId, ym);
    }

    @Tool(description = "Get the top merchants the user spent money at for a given month in INR.")
    public List<MerchantSpend> getTopMerchants(
            @ToolParam(description = "Month in YYYY-MM format, or empty for current month", required = false) String period,
            @ToolParam(description = "Number of merchants to return (1-20), default 5", required = false) Integer limit) {
        YearMonth ym = parseSafePeriod(period);
        int safeLimit = limit == null ? 5 : Math.min(20, Math.max(1, limit));
        record("getTopMerchants · " + ym);
        return analyticsService.getTopMerchants(userId, ym, safeLimit);
    }

    @Tool(description = "Get multi-month category spending trends in INR for the past N months (default 6, max 24).")
    public List<TrendPoint> getTrend(
            @ToolParam(description = "Number of months (1-24), default 6", required = false) Integer months) {
        int safeMonths = months == null ? 6 : Math.min(24, Math.max(1, months));
        record("getTrend · " + safeMonths + "m");
        return analyticsService.getTrends(userId, safeMonths);
    }

    public List<String> getToolsInvoked() {
        return List.copyOf(toolsInvoked);
    }

    private void record(String label) {
        toolsInvoked.add(label);
        if (onToolInvoked != null) {
            onToolInvoked.accept(label);
        }
    }

    private YearMonth parseSafePeriod(String period) {
        if (period == null || period.isBlank()) {
            return MoneyUtils.currentPeriodIst();
        }
        try {
            return YearMonth.parse(period.trim());
        } catch (RuntimeException ex) {
            return MoneyUtils.currentPeriodIst();
        }
    }
}
