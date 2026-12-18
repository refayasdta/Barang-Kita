package com.barangkita.barang_kita.service;

import com.barangkita.barang_kita.entity.ShippingCacheEntry;
import com.barangkita.barang_kita.repository.ShippingCacheRepository;
import com.barangkita.barang_kita.security.ShippingRateLimitException;
import com.barangkita.barang_kita.security.ShippingRateLimiter;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ShippingServiceTest {

    private static class StubShippingService extends ShippingService {
        final AtomicInteger httpCallCount = new AtomicInteger(0);
        String nextBody = "{\"data\":[]}";
        int nextStatus = 200;

        @Override
        @SuppressWarnings("unchecked")
        protected HttpResponse<String> executeHttpRequest(HttpRequest request) {
            httpCallCount.incrementAndGet();
            HttpResponse<String> response = mock(HttpResponse.class);
            when(response.statusCode()).thenReturn(nextStatus);
            when(response.body()).thenReturn(nextBody);
            return response;
        }
    }

    private StubShippingService createService(ShippingRateLimiter limiter, ShippingCacheRepository repo) {
        StubShippingService service = new StubShippingService();
        ReflectionTestUtils.setField(service, "apiKey", "test-key");
        ReflectionTestUtils.setField(service, "originSearch", "bandung");
        ReflectionTestUtils.setField(service, "configuredOriginId", "23");
        ReflectionTestUtils.setField(service, "defaultCouriers", "jne:jnt");
        ReflectionTestUtils.setField(service, "rateLimiter", limiter);
        ReflectionTestUtils.setField(service, "cacheRepository", repo);
        return service;
    }

    @Test
    void normalizesWeightInto1KgBracketsWithCaps() {
        assertEquals(1000, ShippingService.normalizeWeightGrams(0));
        assertEquals(1000, ShippingService.normalizeWeightGrams(100));
        assertEquals(1000, ShippingService.normalizeWeightGrams(1000));
        assertEquals(2000, ShippingService.normalizeWeightGrams(1001));
        assertEquals(2000, ShippingService.normalizeWeightGrams(1500));
        assertEquals(30000, ShippingService.normalizeWeightGrams(999999));
    }

    @Test
    void normalizesQueryWhitespaceAndLength() {
        assertEquals("kota bandung", ShippingService.normalizeQuery("  kota   bandung  "));
        String longQuery = "a".repeat(100);
        assertEquals(ShippingService.MAX_QUERY_LENGTH, ShippingService.normalizeQuery(longQuery).length());
    }

    @Test
    void negativeCachesEmptyResultsSoRepeatInvalidQueriesDoNotDrainQuota() throws Exception {
        ShippingRateLimiter limiter = new ShippingRateLimiter(
                Clock.fixed(Instant.parse("2026-05-01T03:00:00Z"), ShippingRateLimiter.JAKARTA_ZONE),
                20, 5, 10, 95);
        StubShippingService service = createService(limiter, null);
        service.nextBody = "{\"data\":[]}";

        List<Map<String, Object>> first = service.searchDestinations("zzzzunknown", "u@example.com", "1.1.1.1");
        List<Map<String, Object>> second = service.searchDestinations("  ZZZZUNKNOWN  ", "u@example.com", "1.1.1.1");

        assertTrue(first.isEmpty());
        assertTrue(second.isEmpty());
        assertEquals(1, service.httpCallCount.get());
        assertEquals(1, limiter.getGlobalDailyUsed());
    }

    @Test
    void weightCacheBustingHitsSameCacheEntryAndCacheHitsBypassQuota() throws Exception {
        ShippingRateLimiter limiter = new ShippingRateLimiter(
                Clock.fixed(Instant.parse("2026-05-01T03:00:00Z"), ShippingRateLimiter.JAKARTA_ZONE),
                20, 1, 1, 1); // Only 1 upstream hit allowed!
        StubShippingService service = createService(limiter, null);
        service.nextBody = "{\"data\":[{\"code\":\"jne\",\"name\":\"JNE\",\"service\":\"REG\",\"description\":\"Reguler\",\"cost\":15000,\"etd\":\"2-3\"}]}";

        Map<String, Object> first = service.calculateShipping("456", "Jakarta", null, 1001, "u@example.com", "1.1.1.1");
        // Different gram value in the same 2kg bracket -> must hit cache, NOT trigger rate limit!
        Map<String, Object> second = service.calculateShipping("456", "Jakarta", null, 1999, "u@example.com", "1.1.1.1");

        assertEquals(2000, first.get("weight"));
        assertEquals(2000, second.get("weight"));
        assertEquals(1, service.httpCallCount.get());
        assertEquals(1, limiter.getGlobalDailyUsed());

        // Brand-new destination (cache miss) -> blocked because global/user quota of 1 is spent
        assertThrows(
                ShippingRateLimitException.class,
                () -> service.calculateShipping("999", "Surabaya", null, 1000, "u@example.com", "1.1.1.1")
        );
    }

    @Test
    void capsAddressResolutionCandidatesToPreventAmplification() throws Exception {
        ShippingRateLimiter limiter = new ShippingRateLimiter(
                Clock.fixed(Instant.parse("2026-05-01T03:00:00Z"), ShippingRateLimiter.JAKARTA_ZONE),
                20, 10, 10, 95);
        StubShippingService service = createService(limiter, null);
        service.nextBody = "{\"data\":[]}";

        // 8 distinct comma-separated chunks -> should only attempt MAX_ADDRESS_CANDIDATES (3)
        String stuffedAddress = "Alpha, Bravo, Charlie, Delta, Echo, Foxtrot, Golf, Hotel";
        Map<String, Object> resolved = service.resolveDestinationFromAddress(stuffedAddress, "u@example.com", "1.1.1.1");

        assertNull(resolved);
        assertEquals(ShippingService.MAX_ADDRESS_CANDIDATES, service.httpCallCount.get());
    }

    @Test
    void servesFromPostgresPersistentCacheWithoutCallingUpstream() throws Exception {
        ShippingRateLimiter limiter = new ShippingRateLimiter(
                Clock.fixed(Instant.parse("2026-05-01T03:00:00Z"), ShippingRateLimiter.JAKARTA_ZONE),
                20, 5, 10, 95);
        ShippingCacheRepository repo = mock(ShippingCacheRepository.class);
        String cachedJson = "[{\"id\":\"152\",\"label\":\"Jakarta Pusat\",\"city\":\"Jakarta Pusat\"}]";
        when(repo.findById("DEST:jakarta")).thenReturn(Optional.of(
                new ShippingCacheEntry("DEST:jakarta", cachedJson, Instant.now().plus(Duration.ofDays(3)), Instant.now())
        ));

        StubShippingService service = createService(limiter, repo);
        List<Map<String, Object>> results = service.searchDestinations("Jakarta", "u@example.com", "1.1.1.1");

        assertEquals(1, results.size());
        assertEquals("152", results.get(0).get("id"));
        assertEquals(0, service.httpCallCount.get());
        assertEquals(0, limiter.getGlobalDailyUsed());
        verify(repo, never()).save(any());
    }
}
