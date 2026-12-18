package com.barangkita.barang_kita.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class ApiRateLimiterTest {

    private static final class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant start) {
            this.instant = start;
        }

        void advance(Duration d) {
            this.instant = this.instant.plus(d);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    @Test
    void enforcesPerTierLimitsAndRecoversAfterWindow() {
        MutableClock clock = new MutableClock(Instant.parse("2026-05-01T00:00:00Z"));
        ApiRateLimiter limiter = new ApiRateLimiter(clock, 2, 2, 3, 5, 5, Duration.ofMinutes(5));

        ApiRateLimiter.RateLimitDecision d1 = limiter.tryConsume(ApiRateLimiter.Tier.LOGIN, null, "10.0.0.1");
        ApiRateLimiter.RateLimitDecision d2 = limiter.tryConsume(ApiRateLimiter.Tier.LOGIN, null, "10.0.0.1");
        ApiRateLimiter.RateLimitDecision d3 = limiter.tryConsume(ApiRateLimiter.Tier.LOGIN, null, "10.0.0.1");

        assertTrue(d1.allowed());
        assertEquals(1, d1.remaining());
        assertTrue(d2.allowed());
        assertEquals(0, d2.remaining());
        assertFalse(d3.allowed());
        assertTrue(d3.retryAfterSeconds() >= 1);

        // Separate tier (REGISTER) is tracked independently
        assertTrue(limiter.tryConsume(ApiRateLimiter.Tier.REGISTER, null, "10.0.0.1").allowed());

        // Advance past 1-minute window -> LOGIN recovers
        clock.advance(Duration.ofSeconds(61));
        assertTrue(limiter.tryConsume(ApiRateLimiter.Tier.LOGIN, null, "10.0.0.1").allowed());
    }

    @Test
    void enforcesAuthenticatedUserLimitAcrossDifferentIps() {
        MutableClock clock = new MutableClock(Instant.parse("2026-05-01T00:00:00Z"));
        ApiRateLimiter limiter = new ApiRateLimiter(clock, 10, 5, 2, 10, 5, Duration.ofMinutes(5));

        assertTrue(limiter.tryConsume(ApiRateLimiter.Tier.API_WRITE, "user@example.com", "1.1.1.1").allowed());
        assertTrue(limiter.tryConsume(ApiRateLimiter.Tier.API_WRITE, "user@example.com", "2.2.2.2").allowed());
        assertFalse(limiter.tryConsume(ApiRateLimiter.Tier.API_WRITE, "user@example.com", "3.3.3.3").allowed());
    }

    @Test
    void locksEmailAfterConsecutiveFailedLoginsAndResetsAfterLockoutOrSuccess() {
        MutableClock clock = new MutableClock(Instant.parse("2026-05-01T00:00:00Z"));
        ApiRateLimiter limiter = new ApiRateLimiter(clock, 10, 5, 30, 120, 3, Duration.ofMinutes(5));

        assertEquals(0, limiter.recordFailedLogin("Target@Example.com"));
        assertEquals(0, limiter.recordFailedLogin("target@example.com"));
        long locked = limiter.recordFailedLogin("target@example.com");

        assertEquals(300, locked);
        assertEquals(300, limiter.getLoginLockoutRemainingSeconds("target@example.com"));

        // Still locked 2 minutes later
        clock.advance(Duration.ofMinutes(2));
        assertEquals(180, limiter.getLoginLockoutRemainingSeconds("target@example.com"));

        // Unlocked after 5 minutes total
        clock.advance(Duration.ofMinutes(3).plusSeconds(1));
        assertEquals(0, limiter.getLoginLockoutRemainingSeconds("target@example.com"));

        // Clearing on successful login resets failure counter
        assertEquals(0, limiter.recordFailedLogin("target@example.com"));
        assertEquals(0, limiter.recordFailedLogin("target@example.com"));
        limiter.clearFailedLogins("target@example.com");
        assertEquals(0, limiter.recordFailedLogin("target@example.com"));
    }
}
