package com.barangkita.barang_kita.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ApiRateLimiter {

    public enum Tier {
        LOGIN,
        REGISTER,
        API_WRITE,
        API_READ
    }

    public record RateLimitDecision(boolean allowed, int limit, int remaining, long retryAfterSeconds) {
        public static RateLimitDecision allow(int limit, int remaining) {
            return new RateLimitDecision(true, limit, Math.max(0, remaining), 0);
        }

        public static RateLimitDecision deny(int limit, long retryAfterSeconds) {
            return new RateLimitDecision(false, limit, 0, Math.max(1L, retryAfterSeconds));
        }
    }

    private static final long ONE_MINUTE_MS = Duration.ofMinutes(1).toMillis();
    private static final long FIFTEEN_MINUTES_MS = Duration.ofMinutes(15).toMillis();
    private static final int MAX_TRACKED_KEYS = 5000;

    private final Clock clock;
    private final int loginPerMinute;
    private final int registerPer15Min;
    private final int apiWritePerMinute;
    private final int apiReadPerMinute;
    private final int maxFailedLogins;
    private final long loginLockoutMs;

    private final Map<String, Deque<Long>> slidingBuckets = new ConcurrentHashMap<>();
    private final Map<String, FailedLoginState> failedLoginStates = new ConcurrentHashMap<>();

    @Autowired
    public ApiRateLimiter(
            @Value("${security.rate-limit.login-per-minute:10}") int loginPerMinute,
            @Value("${security.rate-limit.register-per-15min:5}") int registerPer15Min,
            @Value("${security.rate-limit.api-write-per-minute:30}") int apiWritePerMinute,
            @Value("${security.rate-limit.api-read-per-minute:120}") int apiReadPerMinute,
            @Value("${security.rate-limit.login-max-failures:5}") int maxFailedLogins,
            @Value("${security.rate-limit.login-lockout-minutes:5}") int loginLockoutMinutes) {
        this(
                Clock.systemUTC(),
                loginPerMinute,
                registerPer15Min,
                apiWritePerMinute,
                apiReadPerMinute,
                maxFailedLogins,
                Duration.ofMinutes(Math.max(1, loginLockoutMinutes))
        );
    }

    public ApiRateLimiter(
            Clock clock,
            int loginPerMinute,
            int registerPer15Min,
            int apiWritePerMinute,
            int apiReadPerMinute,
            int maxFailedLogins,
            Duration loginLockoutDuration) {
        this.clock = clock;
        this.loginPerMinute = Math.max(1, loginPerMinute);
        this.registerPer15Min = Math.max(1, registerPer15Min);
        this.apiWritePerMinute = Math.max(1, apiWritePerMinute);
        this.apiReadPerMinute = Math.max(1, apiReadPerMinute);
        this.maxFailedLogins = Math.max(1, maxFailedLogins);
        this.loginLockoutMs = Math.max(1000L, loginLockoutDuration.toMillis());
    }

    /**
     * Evaluates and records a request against both the authenticated user key (if present) and client IP key.
     */
    public synchronized RateLimitDecision tryConsume(Tier tier, String userKey, String ipKey) {
        long nowMs = clock.millis();
        int limit = getLimitForTier(tier);
        long windowMs = getWindowMsForTier(tier);

        pruneSlidingBucketsIfNeeded(nowMs);

        String bucketUser = buildBucketKey(tier, "user", userKey);
        String bucketIp = buildBucketKey(tier, "ip", ipKey);

        long retryUser = checkRetrySeconds(bucketUser, nowMs, windowMs, limit);
        if (retryUser > 0) {
            return RateLimitDecision.deny(limit, retryUser);
        }

        long retryIp = checkRetrySeconds(bucketIp, nowMs, windowMs, limit);
        if (retryIp > 0) {
            return RateLimitDecision.deny(limit, retryIp);
        }

        int usedUser = recordHit(bucketUser, nowMs);
        int usedIp = recordHit(bucketIp, nowMs);
        int maxUsed = Math.max(usedUser, usedIp);
        return RateLimitDecision.allow(limit, limit - maxUsed);
    }

    /**
     * Checks whether the given email is temporarily locked due to repeated failed login attempts.
     * Returns 0 if not locked, or remaining lockout seconds if locked.
     */
    public synchronized long getLoginLockoutRemainingSeconds(String email) {
        String key = normalizeEmail(email);
        if (key == null) return 0;

        FailedLoginState state = failedLoginStates.get(key);
        if (state == null) return 0;

        long nowMs = clock.millis();
        if (state.lockedUntilMs > nowMs) {
            long waitMs = state.lockedUntilMs - nowMs;
            return Math.max(1L, (waitMs + 999L) / 1000L);
        }
        // Lockout expired -> reset
        if (state.lockedUntilMs > 0) {
            failedLoginStates.remove(key);
        }
        return 0;
    }

    /**
     * Records a failed login attempt for the given email. Returns lockout seconds if this attempt triggered a lockout, else 0.
     */
    public synchronized long recordFailedLogin(String email) {
        String key = normalizeEmail(email);
        if (key == null) return 0;

        long nowMs = clock.millis();
        pruneFailedLoginsIfNeeded(nowMs);

        FailedLoginState state = failedLoginStates.computeIfAbsent(key, k -> new FailedLoginState());
        if (state.lockedUntilMs > nowMs) {
            return Math.max(1L, ((state.lockedUntilMs - nowMs) + 999L) / 1000L);
        }
        // Reset stale failure window if last failure was older than lockout duration
        if (state.lastFailureMs > 0 && (nowMs - state.lastFailureMs) > loginLockoutMs) {
            state.failures = 0;
            state.lockedUntilMs = 0;
        }

        state.failures++;
        state.lastFailureMs = nowMs;

        if (state.failures >= maxFailedLogins) {
            state.lockedUntilMs = nowMs + loginLockoutMs;
            return Math.max(1L, (loginLockoutMs + 999L) / 1000L);
        }
        return 0;
    }

    /**
     * Clears failed login tracking after a successful login.
     */
    public synchronized void clearFailedLogins(String email) {
        String key = normalizeEmail(email);
        if (key != null) {
            failedLoginStates.remove(key);
        }
    }

    private int getLimitForTier(Tier tier) {
        return switch (tier) {
            case LOGIN -> loginPerMinute;
            case REGISTER -> registerPer15Min;
            case API_WRITE -> apiWritePerMinute;
            case API_READ -> apiReadPerMinute;
        };
    }

    private long getWindowMsForTier(Tier tier) {
        return tier == Tier.REGISTER ? FIFTEEN_MINUTES_MS : ONE_MINUTE_MS;
    }

    private long checkRetrySeconds(String key, long nowMs, long windowMs, int limit) {
        if (key == null) return 0;
        Deque<Long> q = slidingBuckets.get(key);
        if (q == null) return 0;

        long cutoff = nowMs - windowMs;
        while (!q.isEmpty() && q.peekFirst() <= cutoff) {
            q.pollFirst();
        }
        if (q.size() >= limit) {
            long waitMs = (q.peekFirst() + windowMs) - nowMs;
            return Math.max(1L, (waitMs + 999L) / 1000L);
        }
        return 0;
    }

    private int recordHit(String key, long nowMs) {
        if (key == null) return 0;
        Deque<Long> q = slidingBuckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        q.addLast(nowMs);
        return q.size();
    }

    private void pruneSlidingBucketsIfNeeded(long nowMs) {
        if (slidingBuckets.size() <= MAX_TRACKED_KEYS) return;
        long cutoff = nowMs - FIFTEEN_MINUTES_MS;
        slidingBuckets.entrySet().removeIf(entry -> {
            Deque<Long> q = entry.getValue();
            while (!q.isEmpty() && q.peekFirst() <= cutoff) {
                q.pollFirst();
            }
            return q.isEmpty();
        });
    }

    private void pruneFailedLoginsIfNeeded(long nowMs) {
        if (failedLoginStates.size() <= MAX_TRACKED_KEYS) return;
        failedLoginStates.entrySet().removeIf(entry -> {
            FailedLoginState s = entry.getValue();
            return s.lockedUntilMs <= nowMs && (nowMs - s.lastFailureMs) > loginLockoutMs;
        });
    }

    private String buildBucketKey(Tier tier, String scope, String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        return tier.name() + ":" + scope + ":" + raw.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeEmail(String email) {
        if (email == null || email.trim().isEmpty()) return null;
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static final class FailedLoginState {
        int failures = 0;
        long lastFailureMs = 0;
        long lockedUntilMs = 0;
    }
}
