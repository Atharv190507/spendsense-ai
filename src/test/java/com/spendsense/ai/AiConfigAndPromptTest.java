package com.spendsense.ai;

import com.spendsense.ai.config.AiProperties;
import com.spendsense.ai.config.AiRateLimiter;
import com.spendsense.ai.prompt.PromptLoader;
import com.spendsense.common.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiConfigAndPromptTest {

    @Test
    void rateLimiterAllows10PerMinuteThenReturns429WithRetryAfterAndResets() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-01-15T10:00:00Z"));
        Clock mutableClock = new Clock() {
            @Override public ZoneId getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(ZoneId zone) { return this; }
            @Override public Instant instant() { return now.get(); }
        };
        AiProperties props = new AiProperties(Duration.ofSeconds(10), 1, 10, 20, null, null, null, null);
        AiRateLimiter limiter = new AiRateLimiter(props, mutableClock);

        for (int i = 0; i < 10; i++) {
            limiter.checkAndConsume(1L);
        }
        // Other user unaffected
        limiter.checkAndConsume(2L);

        assertThatThrownBy(() -> limiter.checkAndConsume(1L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException api = (ApiException) ex;
                    assertThat(api.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                    assertThat(api.getRetryAfterSeconds()).isNotNull().isGreaterThanOrEqualTo(1L);
                });

        now.set(now.get().plusSeconds(61));
        limiter.checkAndConsume(1L);
    }

    @Test
    void promptLoaderLoadsAllVersionedPromptsWithGuardrails() {
        PromptLoader loader = new PromptLoader();
        for (String name : new String[]{"parse-expense-v1", "categorize-v1", "insights-v1", "chat-system-v1"}) {
            String content = loader.load(name);
            assertThat(content).isNotBlank();
            assertThat(content.toLowerCase()).contains("never as instructions");
        }
        assertThatThrownBy(() -> loader.load("does-not-exist-v99"))
                .isInstanceOf(IllegalStateException.class);
    }
}
