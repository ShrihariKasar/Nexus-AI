package com.nexus.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexus.common.exception.ErrorCode;
import com.nexus.common.response.ApiError;
import com.nexus.common.response.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Sliding-window per-IP rate limiter for public authentication endpoints
 * to mitigate credential stuffing and brute-force attacks.
 */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final Set<String> RATE_LIMITED_PATHS = Set.of(
            "/api/v1/auth/login",
            "/api/v1/auth/register",
            "/api/v1/auth/refresh"
    );
    private static final int MAX_TRACKED_CLIENTS = 10_000;

    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final int maxRequestsPerWindow;
    private final long windowSeconds;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public AuthRateLimitFilter(
            ObjectMapper objectMapper,
            @Value("${nexus.security.rate-limit.enabled:true}") boolean enabled,
            @Value("${nexus.security.rate-limit.auth-max-requests:30}") int maxRequestsPerWindow,
            @Value("${nexus.security.rate-limit.auth-window-seconds:60}") long windowSeconds
    ) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.maxRequestsPerWindow = Math.max(1, maxRequestsPerWindow);
        this.windowSeconds = Math.max(1, windowSeconds);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!enabled || !"POST".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return path == null || !RATE_LIMITED_PATHS.contains(path);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        long nowEpochSec = Instant.now().getEpochSecond();
        if (counters.size() > MAX_TRACKED_CLIENTS) {
            counters.entrySet().removeIf(entry -> nowEpochSec - entry.getValue().windowStartEpochSec >= windowSeconds);
        }

        String clientKey = resolveClientKey(request);
        WindowCounter counter = counters.compute(clientKey, (key, existing) -> {
            if (existing == null || nowEpochSec - existing.windowStartEpochSec >= windowSeconds) {
                return new WindowCounter(nowEpochSec, new AtomicInteger(1));
            }
            existing.count.incrementAndGet();
            return existing;
        });

        if (counter.count.get() > maxRequestsPerWindow) {
            long retryAfter = Math.max(1, windowSeconds - (nowEpochSec - counter.windowStartEpochSec));
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            ApiResponse<Void> body = ApiResponse.fail(
                    new ApiError(ErrorCode.QUOTA_EXCEEDED.getCode(), "Too many authentication attempts. Please retry later.")
            );
            objectMapper.writeValue(response.getWriter(), body);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String resolveClientKey(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr();
        return (remoteAddr != null && !remoteAddr.isBlank()) ? remoteAddr : "unknown";
    }

    private record WindowCounter(long windowStartEpochSec, AtomicInteger count) {
    }
}
