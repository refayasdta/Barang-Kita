package com.barangkita.barang_kita.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RateLimitFilterTest {

    private RateLimitFilter filter;
    private ApiRateLimiter limiter;

    @BeforeEach
    void setUp() {
        limiter = new ApiRateLimiter(
                Clock.fixed(Instant.parse("2026-05-01T00:00:00Z"), java.time.ZoneId.of("UTC")),
                2, 1, 2, 3, 5, Duration.ofMinutes(5)
        );
        filter = new RateLimitFilter();
        ReflectionTestUtils.setField(filter, "apiRateLimiter", limiter);
    }

    @Test
    void skipsStaticAssetsHtmlPagesAndShippingEndpoints() {
        assertTrue(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/home")));
        assertTrue(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/js/i18n.js")));
        assertTrue(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/assets/logo.png")));
        assertTrue(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/api/shipping/destinations")));
        assertTrue(filter.shouldNotFilter(new MockHttpServletRequest("POST", "/api/shipping/calculate")));

        assertFalse(filter.shouldNotFilter(new MockHttpServletRequest("POST", "/api/auth/login")));
        assertFalse(filter.shouldNotFilter(new MockHttpServletRequest("POST", "/api/auth/register")));
        assertFalse(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/api/items")));
        assertFalse(filter.shouldNotFilter(new MockHttpServletRequest("POST", "/api/orders")));
    }

    @Test
    void returns429WithRateLimitHeadersWhenLimitExceeded() throws Exception {
        FilterChain chain = mock(FilterChain.class);

        // 1st POST /api/auth/register -> allowed (limit is 1)
        MockHttpServletRequest req1 = new MockHttpServletRequest("POST", "/api/auth/register");
        req1.setRemoteAddr("198.51.100.10");
        MockHttpServletResponse res1 = new MockHttpServletResponse();
        filter.doFilter(req1, res1, chain);

        assertEquals(200, res1.getStatus());
        assertEquals("1", res1.getHeader("X-RateLimit-Limit"));
        assertEquals("0", res1.getHeader("X-RateLimit-Remaining"));
        verify(chain, times(1)).doFilter(req1, res1);

        // 2nd POST /api/auth/register -> 429 Too Many Requests
        MockHttpServletRequest req2 = new MockHttpServletRequest("POST", "/api/auth/register");
        req2.setRemoteAddr("198.51.100.10");
        MockHttpServletResponse res2 = new MockHttpServletResponse();
        filter.doFilter(req2, res2, chain);

        assertEquals(429, res2.getStatus());
        assertNotNull(res2.getHeader("Retry-After"));
        assertTrue(res2.getContentAsString().contains("REGISTER_RATE_LIMIT"));
        verify(chain, never()).doFilter(req2, res2);
    }
}
