package com.spendsense.finance;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

    @Mock BudgetRepository budgetRepository;
    @Mock BudgetAlertRepository budgetAlertRepository;
    @Mock ExpenseRepository expenseRepository;

    @InjectMocks BudgetAlertService budgetAlertService;

    /** Review Focus #3: sequential crossings (50% -> 85% -> 110% -> 120%) create exactly 2 alerts total. */
    @Test
    void createsExactlyOneWarn80AndOneExceeded100AcrossRepeatedSpendCrossings() {
        Category food = new Category(1L, "Food", "#F97316", "utensils", true);
        ReflectionTestUtils.setField(food, "id", 10L);
        Budget budget = new Budget(1L, food, "2026-01", new BigDecimal("10000.00"));
        ReflectionTestUtils.setField(budget, "id", 99L);

        Set<BudgetThreshold> savedThresholds = new HashSet<>();
        when(budgetRepository.findByUserIdAndCategoryIdAndPeriod(1L, 10L, "2026-01"))
                .thenReturn(Optional.of(budget));
        when(budgetAlertRepository.existsByBudgetIdAndThreshold(any(), any()))
                .thenAnswer(inv -> savedThresholds.contains(inv.getArgument(1)));
        doAnswer(inv -> {
            BudgetAlert alert = inv.getArgument(0);
            savedThresholds.add(alert.getThreshold());
            return alert;
        }).when(budgetAlertRepository).save(any(BudgetAlert.class));

        YearMonth jan = YearMonth.of(2026, 1);

        when(expenseRepository.sumByUserAndCategoryBetween(1L, 10L, jan.atDay(1), jan.atEndOfMonth()))
                .thenReturn(new BigDecimal("5000.00"))   // 50% -> none
                .thenReturn(new BigDecimal("8500.00"))   // 85% -> WARN_80
                .thenReturn(new BigDecimal("11000.00"))  // 110% -> EXCEEDED_100
                .thenReturn(new BigDecimal("12000.00")); // 120% -> no duplicate!

        for (int i = 0; i < 4; i++) {
            budgetAlertService.evaluate(1L, 10L, jan);
        }

        assertThat(savedThresholds).containsExactlyInAnyOrder(BudgetThreshold.WARN_80, BudgetThreshold.EXCEEDED_100);
    }
}
