package com.spendsense.finance;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.Instant;

public final class BudgetDtos {

    private BudgetDtos() {}

    public record BudgetUpsertRequest(
            @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "Period must be YYYY-MM")
            String period,

            @NotNull(message = "Limit amount is required")
            @DecimalMin(value = "0.01", message = "Limit amount must be greater than 0")
            @Digits(integer = 10, fraction = 2, message = "Limit must have at most 2 decimal places")
            BigDecimal limitAmount
    ) {}

    public record BudgetStatusResponse(
            Long budgetId,
            Long categoryId,
            String categoryName,
            String categoryColor,
            String period,
            BigDecimal limitAmount,
            BigDecimal spentAmount,
            BigDecimal remainingAmount,
            BigDecimal percentUsed,
            String status
    ) {}

    public record BudgetAlertResponse(
            Long id,
            Long budgetId,
            String categoryName,
            String period,
            BudgetThreshold threshold,
            BigDecimal actualAmount,
            BigDecimal limitAmount,
            Instant triggeredAt,
            boolean acknowledged
    ) {}
}
