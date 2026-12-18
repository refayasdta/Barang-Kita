package com.barangkita.barang_kita.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    @Autowired
    private ApiRateLimiter apiRateLimiter;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path == null || !path.startsWith("/api/")) {
            return true;
        }
        // Shipping has its own dedicated multi-layer quota limiter in ShippingController/ShippingService
        return path.startsWith("/api/shipping/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        ApiRateLimiter.Tier tier = resolveTier(request);
        String userKey = resolveAuthenticatedUser();
        String ipKey = resolveClientIp(request);

        ApiRateLimiter.RateLimitDecision decision = apiRateLimiter.tryConsume(tier, userKey, ipKey);

        response.setHeader("X-RateLimit-Limit", String.valueOf(decision.limit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(decision.remaining()));

        if (!decision.allowed()) {
            long retryAfter = decision.retryAfterSeconds();
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());

            String code = switch (tier) {
                case LOGIN -> "LOGIN_RATE_LIMIT";
                case REGISTER -> "REGISTER_RATE_LIMIT";
                default -> "RATE_LIMIT_EXCEEDED";
            };
            String message = "Terlalu banyak permintaan. Silakan tunggu " + retryAfter + " detik sebelum mencoba lagi.";
            String json = "{\"code\":\"" + code + "\",\"retryAfterSeconds\":" + retryAfter + ",\"error\":\"" + message + "\"}";
            response.getWriter().write(json);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private ApiRateLimiter.Tier resolveTier(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();

        if (path.startsWith("/api/auth/register")) {
            return ApiRateLimiter.Tier.REGISTER;
        }
        if (path.startsWith("/api/auth/")) {
            return ApiRateLimiter.Tier.LOGIN;
        }
        if ("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method) || "OPTIONS".equalsIgnoreCase(method)) {
            return ApiRateLimiter.Tier.API_READ;
        }
        return ApiRateLimiter.Tier.API_WRITE;
    }

    private String resolveAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null && !"anonymousUser".equals(auth.getName())) {
            return auth.getName();
        }
        return null;
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
