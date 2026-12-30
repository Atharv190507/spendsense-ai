package com.spendsense.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "spendsense.ai")
public record AiProperties(
        Duration timeout,
        int maxRetries,
        int rateLimitPerMinute,
        int chatMemoryMaxMessages,
        String parsePromptVersion,
        String categorizePromptVersion,
        String insightsPromptVersion,
        String chatPromptVersion
) {
    public AiProperties {
        if (timeout == null) timeout = Duration.ofSeconds(10);
        if (maxRetries < 0) maxRetries = 1;
        if (rateLimitPerMinute <= 0) rateLimitPerMinute = 10;
        if (chatMemoryMaxMessages <= 0) chatMemoryMaxMessages = 20;
        if (parsePromptVersion == null || parsePromptVersion.isBlank()) parsePromptVersion = "parse-expense-v1";
        if (categorizePromptVersion == null || categorizePromptVersion.isBlank()) categorizePromptVersion = "categorize-v1";
        if (insightsPromptVersion == null || insightsPromptVersion.isBlank()) insightsPromptVersion = "insights-v1";
        if (chatPromptVersion == null || chatPromptVersion.isBlank()) chatPromptVersion = "chat-system-v1";
    }
}
