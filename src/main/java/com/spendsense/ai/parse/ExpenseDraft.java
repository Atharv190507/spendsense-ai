package com.spendsense.ai.parse;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseDraft(
        BigDecimal amount,
        String currency,
        String category,
        LocalDate date,
        String merchant,
        String note,
        boolean valid,
        String promptVersion,
        String model
) {
    /** Structured JSON payload requested from the LLM (no server-owned provenance fields). */
    public record RawParsedExpense(
            BigDecimal amount,
            String category,
            LocalDate date,
            String merchant,
            String note,
            boolean valid
    ) {}
}
