package com.spendsense.ai.config;

import com.spendsense.common.ApiException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AiRateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final int maxRequestsPerMinute;
    private final Clock clock;
    private final ConcurrentHashMap<Long, Deque<Instant>> buckets = new ConcurrentHashMap<>();

    public AiRateLimiter(AiProperties properties, Clock clock) {
        this.maxRequestsPerMinute = properties.rateLimitPerMinute();
        this.clock = clock;
    }

    public void checkAndConsume(Long userId) {
        Instant now = clock.instant();
        Instant cutoff = now.minus(WINDOW);

        Deque<Instant> timestamps = buckets.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && !timestamps.peekFirst().isAfter(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequestsPerMinute) {
                Instant oldest = timestamps.peekFirst();
                long retryAfter = oldest == null ? 60L
                        : Math.max(1L, Duration.between(now, oldest.plus(WINDOW)).getSeconds() + 1L);
                throw ApiException.tooManyRequests(
                        "AI rate limit reached (" + maxRequestsPerMinute + " requests/minute). Please wait and try again.",
                        retryAfter
                );
            }
            timestamps.addLast(now);
        }
    }
}
