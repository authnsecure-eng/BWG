package com.pcmc.bwg.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lightweight sliding-window rate limiter for authentication and OTP
 * endpoints, mirroring the mobile backend's RateLimitingFilter - the admin
 * backend previously had no rate limiting at all on these endpoints.
 */
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;
    private static final int MAX_AUTH_REQUESTS_PER_MIN = 120;
    private static final int MAX_OTP_REQUESTS_PER_MIN = 30;

    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (isRateLimitedPath(path)) {
            boolean isOtp = path.startsWith("/api/otp");
            String key = resolveClientIp(request) + ":" + (isOtp ? "otp" : "auth");
            int limit = isOtp ? MAX_OTP_REQUESTS_PER_MIN : MAX_AUTH_REQUESTS_PER_MIN;
            long now = System.currentTimeMillis();

            WindowCounter counter = counters.compute(key, (k, existing) -> {
                if (existing == null || now - existing.windowStartMs >= WINDOW_MS) {
                    return new WindowCounter(now);
                }
                return existing;
            });

            if (counter.count.incrementAndGet() > limit) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write("{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Too many requests. Please wait a minute and try again.\"}");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    private boolean isRateLimitedPath(String path) {
        return path.startsWith("/api/auth/") || path.startsWith("/api/otp/");
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private static final class WindowCounter {
        final long windowStartMs;
        final AtomicInteger count = new AtomicInteger(0);

        WindowCounter(long windowStartMs) {
            this.windowStartMs = windowStartMs;
        }
    }
}
