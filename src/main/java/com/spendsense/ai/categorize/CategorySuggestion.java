package com.spendsense.ai.categorize;

public record CategorySuggestion(
        String category,
        String source,
        double confidence,
        String reason
) {
    public record RawCategorySuggestion(
            String category,
            double confidence,
            String reason
    ) {}
}
