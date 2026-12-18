package com.barangkita.barang_kita.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ShippingRateLimiter {

    public static final ZoneId JAKARTA_ZONE = ZoneId.of("Asia/Jakarta");

    private static final long ONE_MINUTE_MS = Duration.ofMinutes(1).toMillis();
    private static final long TEN_MINUTES_MS = Duration.ofMinutes(10).toMillis();
    private static final int MAX_TRACKED_KEYS = 2000;

    private final Clock clock;
    private final int requestsPerMinute;
    private final int upstreamPer10Min;
    private final int upstreamPerDay;
    private final int globalDailyBudget;

    private final Map<String, Deque<Long>> endpointMinuteBuckets = new ConcurrentHashMap<>();
    private final Map<String, Deque<Long>> upstreamBurstBuckets = new ConcurrentHashMap<>();
    private final Map<String, DailyCounter> upstreamDailyBuckets = new ConcurrentHashMap<>();

    private LocalDate globalCounterDate;
    private int globalDailyCount = 0;

    @Autowired
    public ShippingRateLimiter(
            @Value("${shipping.rate-limit.requests-per-minute:20}") int requestsPerMinute,
            @Value("${shipping.rate-limit.upstream-per-10min:5}") int upstreamPer10Min,
            @Value("${shipping.rate-limit.upstream-per-day:10}") int upstreamPerDay,
            @Value("${shipping.rate-limit.global-daily-budget:95}") int globalDailyBudget) {
        this(Clock.system(JAKARTA_ZONE), requestsPerMinute, upstreamPer10Min, upstreamPerDay, globalDailyBudget);
    }

    public ShippingRateLimiter(
            Clock clock,
            int requestsPerMinute,
            int upstreamPer10Min,
            int upstreamPerDay,
            int globalDailyBudget) {
        this.clock = clock;
        this.requestsPerMinute = Math.max(1, requestsPerMinute);
        this.upstreamPer10Min = Math.max(1, upstreamPer10Min);
        this.upstreamPerDay = Math.max(1, upstreamPerDay);
        this.globalDailyBudget = Math.max(1, globalDailyBudget);
        this.globalCounterDate = currentDate();
    }

    /**
     * Protects shipping endpoints against rapid spam (applies to both cached and uncached requests).
     */
    public synchronized void checkEndpointLimit(String userKey, String ipKey) {
        long nowMs = clock.millis();
        pruneMapIfNeeded(endpointMinuteBuckets, nowMs, ONE_MINUTE_MS);

        String normalizedUser = normalizeKey("user", userKey);
        String normalizedIp = normalizeKey("ip", ipKey);

        long retryUser = checkSlidingWindowRetry(endpointMinuteBuckets, normalizedUser, nowMs, ONE_MINUTE_MS, requestsPerMinute);
        if (retryUser > 0) {
            throw new ShippingRateLimitException(
                    "ENDPOINT_RATE_LIMIT",
                    "Terlalu banyak permintaan cek ongkir. Silakan tunggu " + retryUser + " detik dan coba lagi.",
                    retryUser
            );
        }

        long retryIp = checkSlidingWindowRetry(endpointMinuteBuckets, normalizedIp, nowMs, ONE_MINUTE_MS, requestsPerMinute);
        if (retryIp > 0) {
            throw new ShippingRateLimitException(
                    "ENDPOINT_RATE_LIMIT",
                    "Terlalu banyak permintaan cek ongkir dari jaringan Anda. Silakan tunggu " + retryIp + " detik dan coba lagi.",
                    retryIp
            );
        }

        recordSlidingWindowHit(endpointMinuteBuckets, normalizedUser, nowMs);
        recordSlidingWindowHit(endpointMinuteBuckets, normalizedIp, nowMs);
    }

    /**
     * Enforces per-user, per-IP, and global daily quotas ONLY right before an actual RajaOngkir HTTP call (cache miss).
     */
    public synchronized void consumeUpstreamQuota(String userKey, String ipKey) {
        long nowMs = clock.millis();
        LocalDate today = currentDate();

        if (!today.equals(globalCounterDate)) {
            globalCounterDate = today;
            globalDailyCount = 0;
            upstreamDailyBuckets.clear();
        }

        pruneMapIfNeeded(upstreamBurstBuckets, nowMs, TEN_MINUTES_MS);

        // 1. Global daily safety budget (e.g., 95 out of 100 free daily hits)
        if (globalDailyCount >= globalDailyBudget) {
            long retrySeconds = secondsUntilNextMidnight();
            throw new ShippingRateLimitException(
                    "DAILY_GLOBAL_LIMIT",
                    "Kuota harian pencarian ongkir baru telah tercapai. Silakan coba lagi besok atau pilih kota utama yang tersedia.",
                    retrySeconds
            );
        }

        String normalizedUser = normalizeKey("user", userKey);
        String normalizedIp = normalizeKey("ip", ipKey);

        // 2. Per-user & per-IP 10-minute burst limit on actual upstream calls
        long retryBurstUser = checkSlidingWindowRetry(upstreamBurstBuckets, normalizedUser, nowMs, TEN_MINUTES_MS, upstreamPer10Min);
        if (retryBurstUser > 0) {
            throw new ShippingRateLimitException(
                    "USER_BURST_LIMIT",
                    "Anda terlalu sering mencari wilayah/ongkir baru. Silakan tunggu " + formatWaitTime(retryBurstUser) + " sebelum mencari wilayah baru lagi.",
                    retryBurstUser
            );
        }

        long retryBurstIp = checkSlidingWindowRetry(upstreamBurstBuckets, normalizedIp, nowMs, TEN_MINUTES_MS, upstreamPer10Min);
        if (retryBurstIp > 0) {
            throw new ShippingRateLimitException(
                    "USER_BURST_LIMIT",
                    "Terlalu banyak pencarian wilayah baru dari jaringan Anda. Silakan tunggu " + formatWaitTime(retryBurstIp) + ".",
                    retryBurstIp
            );
        }

        // 3. Per-user & per-IP daily limit on actual upstream calls
        if (isDailyLimitReached(normalizedUser, today) || isDailyLimitReached(normalizedIp, today)) {
            long retrySeconds = secondsUntilNextMidnight();
            throw new ShippingRateLimitException(
                    "USER_DAILY_LIMIT",
                    "Batas harian pencarian ongkir baru Anda telah tercapai. Kota yang sudah tersimpan di cache tetap bisa digunakan, atau coba lagi besok.",
                    retrySeconds
            );
        }

        // All checks passed -> record upstream consumption
        globalDailyCount++;
        recordSlidingWindowHit(upstreamBurstBuckets, normalizedUser, nowMs);
        recordSlidingWindowHit(upstreamBurstBuckets, normalizedIp, nowMs);
        incrementDailyCounter(normalizedUser, today);
        incrementDailyCounter(normalizedIp, today);
    }

    public synchronized int getGlobalDailyUsed() {
        LocalDate today = currentDate();
        if (!today.equals(globalCounterDate)) {
            return 0;
        }
        return globalDailyCount;
    }

    public int getGlobalDailyBudget() {
        return globalDailyBudget;
    }

    private long checkSlidingWindowRetry(
            Map<String, Deque<Long>> buckets,
            String key,
            long nowMs,
            long windowMs,
            int maxHits) {
        if (key == null) return 0;
        Deque<Long> timestamps = buckets.get(key);
        if (timestamps == null) return 0;

        long cutoff = nowMs - windowMs;
        while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
            timestamps.pollFirst();
        }
        if (timestamps.size() >= maxHits) {
            long oldest = timestamps.peekFirst();
            long waitMs = (oldest + windowMs) - nowMs;
            return Math.max(1L, (waitMs + 999L) / 1000L);
        }
        return 0;
    }

    private void recordSlidingWindowHit(Map<String, Deque<Long>> buckets, String key, long nowMs) {
        if (key == null) return;
        buckets.computeIfAbsent(key, k -> new ArrayDeque<>()).addLast(nowMs);
    }

    private boolean isDailyLimitReached(String key, LocalDate today) {
        if (key == null) return false;
        DailyCounter counter = upstreamDailyBuckets.get(key);
        if (counter == null || !today.equals(counter.date)) {
            return false;
        }
        return counter.count >= upstreamPerDay;
    }

    private void incrementDailyCounter(String key, LocalDate today) {
        if (key == null) return;
        upstreamDailyBuckets.compute(key, (k, existing) -> {
            if (existing == null || !today.equals(existing.date)) {
                return new DailyCounter(today, 1);
            }
            existing.count++;
            return existing;
        });
    }

    private void pruneMapIfNeeded(Map<String, Deque<Long>> buckets, long nowMs, long windowMs) {
        if (buckets.size() <= MAX_TRACKED_KEYS) return;
        long cutoff = nowMs - windowMs;
        buckets.entrySet().removeIf(entry -> {
            Deque<Long> q = entry.getValue();
            while (!q.isEmpty() && q.peekFirst() <= cutoff) {
                q.pollFirst();
            }
            return q.isEmpty();
        });
    }

    private LocalDate currentDate() {
        return Instant.ofEpochMilli(clock.millis()).atZone(JAKARTA_ZONE).toLocalDate();
    }

    private long secondsUntilNextMidnight() {
        ZonedDateTime now = Instant.ofEpochMilli(clock.millis()).atZone(JAKARTA_ZONE);
        ZonedDateTime nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(JAKARTA_ZONE);
        return Math.max(1L, Duration.between(now, nextMidnight).getSeconds());
    }

    private String normalizeKey(String prefix, String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        return prefix + ":" + raw.trim().toLowerCase();
    }

    private String formatWaitTime(long seconds) {
        if (seconds < 60) {
            return seconds + " detik";
        }
        long mins = (seconds + 59) / 60;
        return mins + " menit";
    }

    private static final class DailyCounter {
        final LocalDate date;
        int count;

        DailyCounter(LocalDate date, int count) {
            this.date = date;
            this.count = count;
        }
    }
}
