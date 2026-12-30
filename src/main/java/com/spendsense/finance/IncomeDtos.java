package com.spendsense.finance;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class IncomeDtos {

    private IncomeDtos() {}

    public record IncomeRequest(
            Long categoryId,

            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
            @Digits(integer = 10, fraction = 2, message = "Amount must have at most 2 decimal places")
            BigDecimal amount,

            @Size(max = 120, message = "Source name must be at most 120 characters")
            String sourceName,

            @Size(max = 1000, message = "Note must be at most 1000 characters")
            String note,

            @NotNull(message = "Date is required")
            LocalDate incomeDate
    ) {}

    public record IncomeResponse(
            Long id,
            Long categoryId,
            String categoryName,
            BigDecimal amount,
            String currency,
            String sourceName,
            String note,
            LocalDate incomeDate,
            Instant createdAt
    ) {
        public static IncomeResponse from(Income i) {
            return new IncomeResponse(
                    i.getId(),
                    i.getCategory() != null ? i.getCategory().getId() : null,
                    i.getCategory() != null ? i.getCategory().getName() : null,
                    i.getAmount(),
                    i.getCurrency(),
                    i.getSourceName(),
                    i.getNote(),
                    i.getIncomeDate(),
                    i.getCreatedAt()
            );
        }
    }
}
