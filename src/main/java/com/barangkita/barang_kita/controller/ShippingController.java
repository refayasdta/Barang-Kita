package com.barangkita.barang_kita.controller;

import com.barangkita.barang_kita.security.ShippingRateLimitException;
import com.barangkita.barang_kita.security.ShippingRateLimiter;
import com.barangkita.barang_kita.service.ShippingService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shipping")
public class ShippingController {

    @Autowired
    private ShippingService shippingService;

    @Autowired
    private ShippingRateLimiter rateLimiter;

    @GetMapping("/destinations")
    public ResponseEntity<?> searchDestinations(
            @RequestParam("search") String search,
            HttpServletRequest request) {
        if (!shippingService.isConfigured()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of(
                            "configured", false,
                            "error", "API Key RajaOngkir belum diatur. Tambahkan rajaongkir.api-key di konfigurasi server."
                    ));
        }

        String userKey = resolveAuthenticatedUser();
        String ipKey = resolveClientIp(request);

        try {
            rateLimiter.checkEndpointLimit(userKey, ipKey);
            List<Map<String, Object>> results = shippingService.searchDestinations(search, userKey, ipKey);
            return ResponseEntity.ok(results);
        } catch (ShippingRateLimitException e) {
            return buildRateLimitResponse(e);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("configured", true, "error", e.getMessage()));
        }
    }

    @PostMapping("/calculate")
    public ResponseEntity<?> calculateShipping(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        if (!shippingService.isConfigured()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of(
                            "configured", false,
                            "error", "API Key RajaOngkir belum diatur. Tambahkan rajaongkir.api-key di konfigurasi server."
                    ));
        }

        String userKey = resolveAuthenticatedUser();
        String ipKey = resolveClientIp(request);

        String destinationId = body.get("destinationId") != null ? String.valueOf(body.get("destinationId")) : null;
        String destinationLabel = body.get("destinationLabel") != null ? String.valueOf(body.get("destinationLabel")) : null;
        String destinationSearch = body.get("destinationSearch") != null ? String.valueOf(body.get("destinationSearch")) : null;
        int weight = 1000;
        if (body.get("weight") instanceof Number) {
            weight = ((Number) body.get("weight")).intValue();
        } else if (body.get("weight") != null) {
            try {
                weight = Integer.parseInt(String.valueOf(body.get("weight")));
            } catch (NumberFormatException ignored) {}
        }

        try {
            rateLimiter.checkEndpointLimit(userKey, ipKey);
            Map<String, Object> result = shippingService.calculateShipping(
                    destinationId, destinationLabel, destinationSearch, weight, userKey, ipKey);
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("configured", true);
            response.putAll(result);
            return ResponseEntity.ok(response);
        } catch (ShippingRateLimitException e) {
            return buildRateLimitResponse(e);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Map.of("configured", true, "error", e.getMessage()));
        }
    }

    private ResponseEntity<Map<String, Object>> buildRateLimitResponse(ShippingRateLimitException e) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("configured", true);
        body.put("rateLimited", true);
        body.put("code", e.getCode());
        body.put("retryAfterSeconds", e.getRetryAfterSeconds());
        body.put("error", e.getMessage());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", String.valueOf(e.getRetryAfterSeconds()))
                .body(body);
    }

    private String resolveAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null && !"anonymousUser".equals(auth.getName())) {
            return auth.getName();
        }
        return null;
    }

    private String resolveClientIp(HttpServletRequest request) {
        if (request == null) return null;
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
