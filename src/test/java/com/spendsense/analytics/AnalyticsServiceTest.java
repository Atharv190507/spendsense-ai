package com.spendsense.analytics;

import com.spendsense.analytics.AnalyticsDtos.MonthlySummary;
import com.spendsense.finance.BudgetService;
import com.spendsense.finance.CategoryService;
import com.spendsense.finance.ExpenseRepository;
import com.spendsense.finance.ExpenseRepository.CategoryTotalRow;
import com.spendsense.finance.IncomeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock ExpenseRepository expenseRepository;
    @Mock IncomeRepository incomeRepository;
    @Mock BudgetService budgetService;
    @Mock CategoryService categoryService;

    @InjectMocks AnalyticsService analyticsService;

    @Test
    void computesExactSavingsRateAndFlagsAnomalyAbove150Percent() {
        YearMonth jan = YearMonth.of(2026, 1);
        YearMonth dec = YearMonth.of(2025, 12);
        YearMonth nov = YearMonth.of(2025, 11);
        YearMonth oct = YearMonth.of(2025, 10);

        when(incomeRepository.sumByUserBetween(1L, jan.atDay(1), jan.atEndOfMonth()))
                .thenReturn(new BigDecimal("68000.00"));
        when(expenseRepository.sumByUserBetween(1L, jan.atDay(1), jan.atEndOfMonth()))
                .thenReturn(new BigDecimal("46200.00"));
        when(incomeRepository.sumByUserBetween(1L, dec.atDay(1), dec.atEndOfMonth()))
                .thenReturn(new BigDecimal("68000.00"));
        when(expenseRepository.sumByUserBetween(1L, dec.atDay(1), dec.atEndOfMonth()))
                .thenReturn(new BigDecimal("40000.00"));

        // Food current = 4500.01 vs prior 3 months [2000, 3000, 4000] -> avg 3000, threshold 4500 -> ANOMALY!
        when(expenseRepository.sumByCategoryBetween(1L, jan.atDay(1), jan.atEndOfMonth()))
                .thenReturn(List.of(row(10L, "Food", "#F97316", "4500.01")));
        when(expenseRepository.sumByCategoryBetween(1L, dec.atDay(1), dec.atEndOfMonth()))
                .thenReturn(List.of(row(10L, "Food", "#F97316", "4000.00")));
        when(expenseRepository.sumByCategoryBetween(1L, nov.atDay(1), nov.atEndOfMonth()))
                .thenReturn(List.of(row(10L, "Food", "#F97316", "3000.00")));
        when(expenseRepository.sumByCategoryBetween(1L, oct.atDay(1), oct.atEndOfMonth()))
                .thenReturn(List.of(row(10L, "Food", "#F97316", "2000.00")));
        when(budgetService.getBudgetStatuses(eq(1L), any())).thenReturn(List.of());

        MonthlySummary summary = analyticsService.getMonthlySummary(1L, jan);

        assertThat(summary.netSavings()).isEqualByComparingTo("21800.00");
        assertThat(summary.savingsRatePct()).isEqualByComparingTo("32.06");
        assertThat(summary.anomalies()).hasSize(1);
        assertThat(summary.anomalies().get(0).threeMonthAverage()).isEqualByComparingTo("3000.00");
        assertThat(summary.anomalies().get(0).ratio()).isEqualByComparingTo("1.50");
    }

    /** Review Focus #4: zero prior history never triggers divide-by-zero or false-positive anomaly. */
    @Test
    void doesNotFlagNewCategoryWithZeroPriorHistoryAndHandlesZeroIncome() {
        YearMonth jan = YearMonth.of(2026, 1);
        when(incomeRepository.sumByUserBetween(eq(1L), any(), any())).thenReturn(BigDecimal.ZERO);
        when(expenseRepository.sumByUserBetween(1L, jan.atDay(1), jan.atEndOfMonth()))
                .thenReturn(new BigDecimal("100.00"));
        when(expenseRepository.sumByUserBetween(eq(1L), eq(jan.minusMonths(1).atDay(1)), any()))
                .thenReturn(BigDecimal.ZERO);
        when(expenseRepository.sumByCategoryBetween(1L, jan.atDay(1), jan.atEndOfMonth()))
                .thenReturn(List.of(row(99L, "NewCat", "#000000", "100.00")));
        when(expenseRepository.sumByCategoryBetween(eq(1L), eq(jan.minusMonths(1).atDay(1)), any())).thenReturn(List.of());
        when(expenseRepository.sumByCategoryBetween(eq(1L), eq(jan.minusMonths(2).atDay(1)), any())).thenReturn(List.of());
        when(expenseRepository.sumByCategoryBetween(eq(1L), eq(jan.minusMonths(3).atDay(1)), any())).thenReturn(List.of());
        when(budgetService.getBudgetStatuses(eq(1L), any())).thenReturn(List.of());

        MonthlySummary summary = analyticsService.getMonthlySummary(1L, jan);

        assertThat(summary.savingsRatePct()).isEqualByComparingTo("0.00");
        assertThat(summary.anomalies()).isEmpty();
    }

    private CategoryTotalRow row(Long id, String name, String color, String total) {
        return new CategoryTotalRow() {
            @Override public Long getCategoryId() { return id; }
            @Override public String getCategoryName() { return name; }
            @Override public String getCategoryColor() { return color; }
            @Override public BigDecimal getTotal() { return new BigDecimal(total); }
        };
    }
}
