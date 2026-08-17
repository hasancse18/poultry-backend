package com.poultrysaas.common.security;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Lightweight in-memory login attempt limiter. Tracks failed attempts per
 * (client IP + username) and blocks further login attempts for the configured
 * window once the threshold is exceeded. This is process-local; a shared store
 * (Redis/DB) would be required for multi-instance deployments.
 */
@Component
public class LoginAttemptService {

    private static final int DEFAULT_MAX_ATTEMPTS = 5;
    private static final long DEFAULT_WINDOW_SECONDS = 900;

    private final int maxAttempts;
    private final long windowSeconds;
    private final ConcurrentHashMap<String, AttemptState> attempts = new ConcurrentHashMap<>();

    public LoginAttemptService(
            @Value("${app.security.login-max-attempts:5}") int maxAttempts,
            @Value("${app.security.login-window-seconds:900}") long windowSeconds) {
        this.maxAttempts = maxAttempts > 0 ? maxAttempts : DEFAULT_MAX_ATTEMPTS;
        this.windowSeconds = windowSeconds > 0 ? windowSeconds : DEFAULT_WINDOW_SECONDS;
    }

    public boolean isBlocked(String key) {
        AttemptState state = attempts.get(key);
        if (state == null) {
            return false;
        }
        if (state.blockedUntil != null && Instant.now().isAfter(state.blockedUntil)) {
            attempts.remove(key);
            return false;
        }
        return state.blockedUntil != null || state.failures >= maxAttempts;
    }

    public void recordFailure(String key) {
        attempts.compute(key, (k, state) -> {
            AttemptState current = state == null || expired(state) ? new AttemptState() : state;
            current.failures++;
            if (current.failures >= maxAttempts) {
                current.blockedUntil = Instant.now().plusSeconds(windowSeconds);
            }
            return current;
        });
    }

    public void recordSuccess(String key) {
        attempts.remove(key);
    }

    private boolean expired(AttemptState state) {
        return state.windowStart.plusSeconds(windowSeconds).isBefore(Instant.now());
    }

    private static final class AttemptState {
        private final Instant windowStart = Instant.now();
        private int failures;
        private Instant blockedUntil;
    }
}
