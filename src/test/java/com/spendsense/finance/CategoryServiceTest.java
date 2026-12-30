package com.spendsense.finance;

import com.spendsense.common.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock CategoryRepository categoryRepository;
    @Mock ExpenseRepository expenseRepository;
    @Mock IncomeRepository incomeRepository;
    @Mock BudgetRepository budgetRepository;

    @InjectMocks CategoryService categoryService;

    @Test
    void deletingCategoryUsedByExpensesThrows409() {
        Category food = new Category(1L, "Food", "#F97316", "utensils", true);
        ReflectionTestUtils.setField(food, "id", 5L);
        when(categoryRepository.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(food));
        when(expenseRepository.existsByUserIdAndCategoryId(1L, 5L)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.delete(1L, 5L))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void crossUserAccessThrows404() {
        when(categoryRepository.findByIdAndUserId(5L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.requireOwned(2L, 5L))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void duplicateNameForSameUserThrows409() {
        when(categoryRepository.existsByUserIdAndNameIgnoreCase(1L, "Food")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(1L, new CategoryDtos.CategoryRequest("Food", "#000000", "tag")))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);
    }
}
