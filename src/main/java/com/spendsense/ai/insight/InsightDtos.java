package com.spendsense.ai.insight;

import com.spendsense.analytics.AnalyticsDtos.MonthlySummary;

import java.time.Instant;

public final class InsightDtos {

    private InsightDtos() {}

    public record InsightResponse(
            String period,
            String content,
            String promptVersion,
            String model,
            Instant generatedAt,
            boolean cached,
            boolean fallback,
            MonthlySummary summary
    ) {}
}
