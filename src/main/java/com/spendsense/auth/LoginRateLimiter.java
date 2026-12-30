package com.spendsense.auth;

import com.spendsense.common.ApiException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginRateLimiter {

    static final int MAX_ATTEMPTS = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private final Clock clock;
    private final ConcurrentHashMap<String, AttemptWindow> windows = new ConcurrentHashMap<>();

    public LoginRateLimiter() {
        this(Clock.systemUTC());
    }

    public LoginRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public void checkAllowed(String email, String ipAddress) {
        String key = buildKey(email, ipAddress);
        Instant now = clock.instant();
        AttemptWindow window = windows.get(key);
        if (window != null && window.expiresAt().isAfter(now) && window.count() >= MAX_ATTEMPTS) {
            long retryAfter = Math.max(1L, Duration.between(now, window.expiresAt()).getSeconds());
            throw ApiException.tooManyRequests(
                    "Too many failed login attempts. Try again later.", retryAfter);
        }
    }

    public void recordFailure(String email, String ipAddress) {
        String key = buildKey(email, ipAddress);
        Instant now = clock.instant();
        windows.compute(key, (k, existing) -> {
            if (existing == null || !existing.expiresAt().isAfter(now)) {
                return new AttemptWindow(1, now.plus(WINDOW));
            }
            return new AttemptWindow(existing.count() + 1, existing.expiresAt());
        });
    }

    public void clear(String email, String ipAddress) {
        windows.remove(buildKey(email, ipAddress));
    }

    private String buildKey(String email, String ipAddress) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase();
        String normalizedIp = ipAddress == null ? "unknown" : ipAddress.trim();
        return TokenHashUtil.sha256Hex(normalizedEmail + "|" + normalizedIp);
    }

    private record AttemptWindow(int count, Instant expiresAt) {}
}
