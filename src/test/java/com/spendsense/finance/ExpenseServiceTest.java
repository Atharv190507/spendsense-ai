package com.spendsense.finance;

import com.spendsense.common.ApiException;
import com.spendsense.common.MoneyUtils;
import com.spendsense.finance.ExpenseDtos.ExpenseRequest;
import com.spendsense.finance.ExpenseDtos.ExpenseResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock ExpenseRepository expenseRepository;
    @Mock CategoryService categoryService;
    @Mock ApplicationEventPublisher eventPublisher;

    @InjectMocks ExpenseService expenseService;

    @Test
    void rejectsNonPositiveAmountAndFarFutureDate() {
        ExpenseRequest zeroReq = new ExpenseRequest(1L, BigDecimal.ZERO, "Swiggy", null, MoneyUtils.todayIst(), ExpenseSource.MANUAL, Set.of());
        assertThatThrownBy(() -> expenseService.create(1L, zeroReq))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);

        ExpenseRequest futureReq = new ExpenseRequest(1L, new BigDecimal("100"), "Swiggy", null, MoneyUtils.todayIst().plusDays(2), ExpenseSource.MANUAL, Set.of());
        assertThatThrownBy(() -> expenseService.create(1L, futureReq))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void updateMovingCategoryAndMonthPublishesEventsForBothOldAndNew() {
        Category food = new Category(1L, "Food", "#F97316", "utensils", true);
        ReflectionTestUtils.setField(food, "id", 10L);
        Category transport = new Category(1L, "Transport", "#0EA5E9", "car", true);
        ReflectionTestUtils.setField(transport, "id", 20L);

        Expense existing = new Expense(1L, food, new BigDecimal("500"), "Swiggy", null,
                LocalDate.of(2026, 1, 10), ExpenseSource.MANUAL, Set.of());
        ReflectionTestUtils.setField(existing, "id", 77L);

        when(expenseRepository.findByIdAndUserId(77L, 1L)).thenReturn(Optional.of(existing));
        when(categoryService.requireOwned(1L, 20L)).thenReturn(transport);

        ExpenseRequest moveReq = new ExpenseRequest(20L, new BigDecimal("650"), "Uber", "Airport",
                LocalDate.of(2026, 2, 5), ExpenseSource.MANUAL, Set.of("work"));
        ExpenseResponse res = expenseService.update(1L, 77L, moveReq);

        assertThat(res.categoryName()).isEqualTo("Transport");
        assertThat(res.amount()).isEqualByComparingTo("650.00");
        verify(eventPublisher).publishEvent(new ExpenseChangedEvent(1L, 20L, YearMonth.of(2026, 2)));
        verify(eventPublisher).publishEvent(new ExpenseChangedEvent(1L, 10L, YearMonth.of(2026, 1)));
    }
}
