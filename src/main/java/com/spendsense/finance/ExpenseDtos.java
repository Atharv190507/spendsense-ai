package com.spendsense.finance;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

public final class ExpenseDtos {

    private ExpenseDtos() {}

    public record ExpenseRequest(
            @NotNull(message = "Category is required")
            Long categoryId,

            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
            @Digits(integer = 10, fraction = 2, message = "Amount must have at most 2 decimal places")
            BigDecimal amount,

            @Size(max = 120, message = "Merchant must be at most 120 characters")
            String merchant,

            @Size(max = 1000, message = "Note must be at most 1000 characters")
            String note,

            @NotNull(message = "Date is required")
            LocalDate expenseDate,

            ExpenseSource source,

            Set<@Size(max = 40) String> tags
    ) {}

    public record ExpenseResponse(
            Long id,
            Long categoryId,
            String categoryName,
            String categoryColor,
            String categoryIcon,
            BigDecimal amount,
            String currency,
            String merchant,
            String note,
            LocalDate expenseDate,
            ExpenseSource source,
            Set<String> tags,
            Instant createdAt
    ) {
        public static ExpenseResponse from(Expense e) {
            return new ExpenseResponse(
                    e.getId(),
                    e.getCategory().getId(),
                    e.getCategory().getName(),
                    e.getCategory().getColor(),
                    e.getCategory().getIcon(),
                    e.getAmount(),
                    e.getCurrency(),
                    e.getMerchant(),
                    e.getNote(),
                    e.getExpenseDate(),
                    e.getSource(),
                    e.getTags(),
                    e.getCreatedAt()
            );
        }
    }
}
