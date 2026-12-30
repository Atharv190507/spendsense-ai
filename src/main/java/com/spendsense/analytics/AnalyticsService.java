package com.spendsense.analytics;

import com.spendsense.analytics.AnalyticsDtos.AnomalyFlag;
import com.spendsense.analytics.AnalyticsDtos.CategorySpend;
import com.spendsense.analytics.AnalyticsDtos.CategorySpendDetail;
import com.spendsense.analytics.AnalyticsDtos.MerchantSpend;
import com.spendsense.analytics.AnalyticsDtos.MonthlySummary;
import com.spendsense.analytics.AnalyticsDtos.TrendPoint;
import com.spendsense.common.MoneyUtils;
import com.spendsense.finance.BudgetDtos.BudgetStatusResponse;
import com.spendsense.finance.BudgetService;
import com.spendsense.finance.Category;
import com.spendsense.finance.CategoryService;
import com.spendsense.finance.ExpenseRepository;
import com.spendsense.finance.ExpenseRepository.CategoryTotalRow;
import com.spendsense.finance.IncomeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AnalyticsService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal THREE = new BigDecimal("3");
    private static final BigDecimal ANOMALY_MULTIPLIER = new BigDecimal("1.5");

    private final ExpenseRepository expenseRepository;
    private final IncomeRepository incomeRepository;
    private final BudgetService budgetService;
    private final CategoryService categoryService;

    public AnalyticsService(
            ExpenseRepository expenseRepository,
            IncomeRepository incomeRepository,
            BudgetService budgetService,
            CategoryService categoryService) {
        this.expenseRepository = expenseRepository;
        this.incomeRepository = incomeRepository;
        this.budgetService = budgetService;
        this.categoryService = categoryService;
    }

    @Transactional(readOnly = true)
    public MonthlySummary getMonthlySummary(Long userId, YearMonth period) {
        YearMonth previous = period.minusMonths(1);

        BigDecimal totalIncome = MoneyUtils.safeZero(
                incomeRepository.sumByUserBetween(userId, period.atDay(1), period.atEndOfMonth()));
        BigDecimal totalExpense = MoneyUtils.safeZero(
                expenseRepository.sumByUserBetween(userId, period.atDay(1), period.atEndOfMonth()));
        BigDecimal netSavings = totalIncome.subtract(totalExpense);
        BigDecimal savingsRatePct = computeRate(netSavings, totalIncome);

        BigDecimal prevIncome = MoneyUtils.safeZero(
                incomeRepository.sumByUserBetween(userId, previous.atDay(1), previous.atEndOfMonth()));
        BigDecimal prevExpense = MoneyUtils.safeZero(
                expenseRepository.sumByUserBetween(userId, previous.atDay(1), previous.atEndOfMonth()));
        BigDecimal expenseDelta = totalExpense.subtract(prevExpense);
        BigDecimal prevSavingsRate = computeRate(prevIncome.subtract(prevExpense), prevIncome);

        List<CategoryTotalRow> currentRows = expenseRepository.sumByCategoryBetween(
                userId, period.atDay(1), period.atEndOfMonth());
        Map<Long, BigDecimal> prevByCategory = new HashMap<>();
        for (CategoryTotalRow row : expenseRepository.sumByCategoryBetween(userId, previous.atDay(1), previous.atEndOfMonth())) {
            prevByCategory.put(row.getCategoryId(), MoneyUtils.safeZero(row.getTotal()));
        }

        List<CategorySpend> topCategories = currentRows.stream()
                .map(row -> {
                    BigDecimal catTotal = MoneyUtils.safeZero(row.getTotal());
                    BigDecimal prevCatTotal = prevByCategory.getOrDefault(row.getCategoryId(), MoneyUtils.ZERO);
                    BigDecimal share = computeRate(catTotal, totalExpense);
                    return new CategorySpend(
                            row.getCategoryId(),
                            row.getCategoryName(),
                            row.getCategoryColor(),
                            catTotal,
                            share,
                            prevCatTotal,
                            catTotal.subtract(prevCatTotal)
                    );
                })
                .toList();

        List<AnomalyFlag> anomalies = detectAnomalies(userId, period, currentRows);
        List<BudgetStatusResponse> budgets = budgetService.getBudgetStatuses(userId, period);

        return new MonthlySummary(
                period.toString(),
                totalIncome,
                totalExpense,
                netSavings,
                savingsRatePct,
                prevExpense,
                expenseDelta,
                prevSavingsRate,
                topCategories,
                anomalies,
                budgets
        );
    }

    @Transactional(readOnly = true)
    public List<TrendPoint> getTrends(Long userId, int months) {
        int clamped = Math.min(24, Math.max(1, months));
        YearMonth end = MoneyUtils.currentPeriodIst();
        YearMonth start = end.minusMonths(clamped - 1L);

        List<TrendPoint> points = new ArrayList<>();
        for (YearMonth cursor = start; !cursor.isAfter(end); cursor = cursor.plusMonths(1)) {
            List<CategoryTotalRow> rows = expenseRepository.sumByCategoryBetween(
                    userId, cursor.atDay(1), cursor.atEndOfMonth());
            for (CategoryTotalRow row : rows) {
                points.add(new TrendPoint(cursor.toString(), row.getCategoryName(), MoneyUtils.safeZero(row.getTotal())));
            }
        }
        return points;
    }

    @Transactional(readOnly = true)
    public CategorySpendDetail getCategorySpend(Long userId, String categoryName, YearMonth period) {
        Optional<Category> catOpt = categoryService.findByNameForUser(userId, categoryName);
        if (catOpt.isEmpty()) {
            return new CategorySpendDetail(period.toString(), categoryName, MoneyUtils.ZERO,
                    MoneyUtils.ZERO, MoneyUtils.ZERO, MoneyUtils.ZERO, List.of());
        }
        Category cat = catOpt.get();
        YearMonth previous = period.minusMonths(1);
        BigDecimal current = MoneyUtils.safeZero(expenseRepository.sumByUserAndCategoryBetween(
                userId, cat.getId(), period.atDay(1), period.atEndOfMonth()));
        BigDecimal prevTotal = MoneyUtils.safeZero(expenseRepository.sumByUserAndCategoryBetween(
                userId, cat.getId(), previous.atDay(1), previous.atEndOfMonth()));
        BigDecimal monthExpense = MoneyUtils.safeZero(expenseRepository.sumByUserBetween(
                userId, period.atDay(1), period.atEndOfMonth()));
        List<MerchantSpend> topMerchants = expenseRepository.topMerchantsByCategoryBetween(
                        userId, cat.getId(), period.atDay(1), period.atEndOfMonth())
                .stream()
                .limit(5)
                .map(r -> new MerchantSpend(r.getMerchant(), MoneyUtils.safeZero(r.getTotal()), r.getTxCount()))
                .toList();

        return new CategorySpendDetail(
                period.toString(),
                cat.getName(),
                current,
                prevTotal,
                current.subtract(prevTotal),
                computeRate(current, monthExpense),
                topMerchants
        );
    }

    @Transactional(readOnly = true)
    public List<MerchantSpend> getTopMerchants(Long userId, YearMonth period, int limit) {
        int clamped = Math.min(20, Math.max(1, limit));
        return expenseRepository.topMerchantsBetween(userId, period.atDay(1), period.atEndOfMonth())
                .stream()
                .limit(clamped)
                .map(r -> new MerchantSpend(r.getMerchant(), MoneyUtils.safeZero(r.getTotal()), r.getTxCount()))
                .toList();
    }

    private List<AnomalyFlag> detectAnomalies(Long userId, YearMonth period, List<CategoryTotalRow> currentRows) {
        Map<Long, BigDecimal> priorTotals = new HashMap<>();
        for (int i = 1; i <= 3; i++) {
            YearMonth prev = period.minusMonths(i);
            for (CategoryTotalRow row : expenseRepository.sumByCategoryBetween(userId, prev.atDay(1), prev.atEndOfMonth())) {
                priorTotals.merge(row.getCategoryId(), MoneyUtils.safeZero(row.getTotal()), BigDecimal::add);
            }
        }

        List<AnomalyFlag> anomalies = new ArrayList<>();
        for (CategoryTotalRow row : currentRows) {
            BigDecimal current = MoneyUtils.safeZero(row.getTotal());
            BigDecimal threeMonthSum = priorTotals.getOrDefault(row.getCategoryId(), MoneyUtils.ZERO);
            BigDecimal average = threeMonthSum.divide(THREE, MoneyUtils.SCALE, MoneyUtils.ROUNDING);
            // Guard against divide-by-zero / false positives on brand-new categories with zero prior spend
            if (average.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal threshold = average.multiply(ANOMALY_MULTIPLIER);
            if (current.compareTo(threshold) > 0) {
                BigDecimal ratio = current.divide(average, MoneyUtils.SCALE, MoneyUtils.ROUNDING);
                anomalies.add(new AnomalyFlag(row.getCategoryId(), row.getCategoryName(), current, average, ratio));
            }
        }
        anomalies.sort(Comparator.comparing(AnomalyFlag::ratio).reversed());
        return anomalies;
    }

    private BigDecimal computeRate(BigDecimal numerator, BigDecimal denominator) {
        if (denominator == null || denominator.compareTo(BigDecimal.ZERO) <= 0) {
            return MoneyUtils.ZERO;
        }
        return numerator.multiply(HUNDRED).divide(denominator, MoneyUtils.SCALE, MoneyUtils.ROUNDING);
    }
}
