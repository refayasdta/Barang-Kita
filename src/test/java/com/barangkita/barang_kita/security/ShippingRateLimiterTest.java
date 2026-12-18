package com.barangkita.barang_kita.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ShippingRateLimiterTest {

    private static final class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone;

        MutableClock(Instant start, ZoneId zone) {
            this.instant = start;
            this.zone = zone;
        }

        void advance(Duration duration) {
            this.instant = this.instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new MutableClock(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }

    @Test
    void enforcesEndpointPerMinuteLimitAndRecoversAfterWindow() {
        MutableClock clock = new MutableClock(Instant.parse("2026-05-01T03:00:00Z"), ShippingRateLimiter.JAKARTA_ZONE);
        ShippingRateLimiter limiter = new ShippingRateLimiter(clock, 3, 5, 10, 95);

        limiter.checkEndpointLimit("user@a.com", "1.1.1.1");
        limiter.checkEndpointLimit("user@a.com", "1.1.1.1");
        limiter.checkEndpointLimit("user@a.com", "1.1.1.1");

        ShippingRateLimitException ex = assertThrows(
                ShippingRateLimitException.class,
                () -> limiter.checkEndpointLimit("user@a.com", "1.1.1.1")
        );
        assertEquals("ENDPOINT_RATE_LIMIT", ex.getCode());
        assertTrue(ex.getRetryAfterSeconds() >= 1);

        clock.advance(Duration.ofSeconds(61));
        assertDoesNotThrow(() -> limiter.checkEndpointLimit("user@a.com", "1.1.1.1"));
    }

    @Test
    void enforcesPerUserBurstAndDailyUpstreamLimits() {
        MutableClock clock = new MutableClock(
                ZonedDateTime.of(2026, 5, 1, 10, 0, 0, 0, ShippingRateLimiter.JAKARTA_ZONE).toInstant(),
                ShippingRateLimiter.JAKARTA_ZONE
        );
        // burst = 2 per 10min, daily = 3 per user, global = 95
        ShippingRateLimiter limiter = new ShippingRateLimiter(clock, 20, 2, 3, 95);

        limiter.consumeUpstreamQuota("buyer@example.com", "10.0.0.1");
        limiter.consumeUpstreamQuota("buyer@example.com", "10.0.0.1");

        ShippingRateLimitException burstEx = assertThrows(
                ShippingRateLimitException.class,
                () -> limiter.consumeUpstreamQuota("buyer@example.com", "10.0.0.1")
        );
        assertEquals("USER_BURST_LIMIT", burstEx.getCode());

        // Advance 11 minutes -> burst resets, 3rd daily call succeeds, 4th hits daily limit
        clock.advance(Duration.ofMinutes(11));
        assertDoesNotThrow(() -> limiter.consumeUpstreamQuota("buyer@example.com", "10.0.0.1"));

        ShippingRateLimitException dailyEx = assertThrows(
                ShippingRateLimitException.class,
                () -> limiter.consumeUpstreamQuota("buyer@example.com", "10.0.0.1")
        );
        assertEquals("USER_DAILY_LIMIT", dailyEx.getCode());

        // Advance past midnight WIB -> resets cleanly
        clock.advance(Duration.ofHours(15));
        assertDoesNotThrow(() -> limiter.consumeUpstreamQuota("buyer@example.com", "10.0.0.1"));
    }

    @Test
    void blocksSecondAccountFromSameIpWhenIpDailyLimitReached() {
        MutableClock clock = new MutableClock(Instant.parse("2026-05-01T03:00:00Z"), ShippingRateLimiter.JAKARTA_ZONE);
        ShippingRateLimiter limiter = new ShippingRateLimiter(clock, 20, 5, 2, 95);

        limiter.consumeUpstreamQuota("acc1@example.com", "203.0.113.5");
        limiter.consumeUpstreamQuota("acc1@example.com", "203.0.113.5");

        ShippingRateLimitException ex = assertThrows(
                ShippingRateLimitException.class,
                () -> limiter.consumeUpstreamQuota("acc2@example.com", "203.0.113.5")
        );
        assertEquals("USER_DAILY_LIMIT", ex.getCode());
    }

    @Test
    void enforcesGlobalDailyBudgetAcrossAllUsers() {
        MutableClock clock = new MutableClock(
                ZonedDateTime.of(2026, 5, 1, 22, 0, 0, 0, ShippingRateLimiter.JAKARTA_ZONE).toInstant(),
                ShippingRateLimiter.JAKARTA_ZONE
        );
        ShippingRateLimiter limiter = new ShippingRateLimiter(clock, 20, 5, 10, 3);

        limiter.consumeUpstreamQuota("u1@example.com", "1.1.1.1");
        limiter.consumeUpstreamQuota("u2@example.com", "2.2.2.2");
        limiter.consumeUpstreamQuota("u3@example.com", "3.3.3.3");

        assertEquals(3, limiter.getGlobalDailyUsed());

        ShippingRateLimitException ex = assertThrows(
                ShippingRateLimitException.class,
                () -> limiter.consumeUpstreamQuota("u4@example.com", "4.4.4.4")
        );
        assertEquals("DAILY_GLOBAL_LIMIT", ex.getCode());

        // Advance past midnight WIB -> global budget resets
        clock.advance(Duration.ofHours(3));
        assertEquals(0, limiter.getGlobalDailyUsed());
        assertDoesNotThrow(() -> limiter.consumeUpstreamQuota("u4@example.com", "4.4.4.4"));
    }
}
