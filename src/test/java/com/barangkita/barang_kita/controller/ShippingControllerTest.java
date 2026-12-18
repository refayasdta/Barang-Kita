package com.barangkita.barang_kita.controller;

import com.barangkita.barang_kita.security.ShippingRateLimitException;
import com.barangkita.barang_kita.security.ShippingRateLimiter;
import com.barangkita.barang_kita.service.ShippingService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ShippingControllerTest {

    private ShippingService shippingService;
    private ShippingRateLimiter rateLimiter;
    private ShippingController controller;

    @BeforeEach
    void setUp() {
        shippingService = mock(ShippingService.class);
        rateLimiter = mock(ShippingRateLimiter.class);
        controller = new ShippingController();
        ReflectionTestUtils.setField(controller, "shippingService", shippingService);
        ReflectionTestUtils.setField(controller, "rateLimiter", rateLimiter);
    }

    @Test
    void searchDestinationsReturns429WithRetryAfterWhenRateLimited() {
        when(shippingService.isConfigured()).thenReturn(true);
        doThrow(new ShippingRateLimitException("USER_BURST_LIMIT", "Terlalu sering", 180))
                .when(rateLimiter).checkEndpointLimit(any(), any());

        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getRemoteAddr()).thenReturn("127.0.0.1");

        ResponseEntity<?> response = controller.searchDestinations("bandung", req);

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
        assertEquals("180", response.getHeaders().getFirst("Retry-After"));
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals(true, body.get("rateLimited"));
        assertEquals("USER_BURST_LIMIT", body.get("code"));
    }

    @Test
    void calculateShippingReturns429WhenUpstreamQuotaExceeded() throws Exception {
        when(shippingService.isConfigured()).thenReturn(true);
        when(shippingService.calculateShipping(any(), any(), any(), anyInt(), any(), any()))
                .thenThrow(new ShippingRateLimitException("DAILY_GLOBAL_LIMIT", "Kuota harian penuh", 3600));

        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getRemoteAddr()).thenReturn("127.0.0.1");

        ResponseEntity<?> response = controller.calculateShipping(
                Map.of("destinationId", "152", "weight", 1000),
                req
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
        assertEquals("3600", response.getHeaders().getFirst("Retry-After"));
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("DAILY_GLOBAL_LIMIT", body.get("code"));
    }
}
