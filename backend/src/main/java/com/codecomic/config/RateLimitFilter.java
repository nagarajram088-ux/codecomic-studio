package com.codecomic.config;

import com.codecomic.dto.ApiError;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_COUNTER_KEYS = 2000;
    private static final UrlPathHelper PATH_HELPER = new UrlPathHelper();

    private final int maxAnalyzePerMinute;
    private final ObjectMapper objectMapper;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public RateLimitFilter(
        @Value("${app.rate-limit.requests-per-minute:60}") int maxAnalyzePerMinute,
        ObjectMapper objectMapper
    ) {
        this.maxAnalyzePerMinute = Math.max(5, maxAnalyzePerMinute);
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = PATH_HELPER.getPathWithinApplication(request);
        return !path.startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String path = PATH_HELPER.getPathWithinApplication(request);
        boolean isAnalyze = path.startsWith("/api/v1/analyze");
        String bucket = isAnalyze ? "analyze" : "api";
        int limit = isAnalyze ? maxAnalyzePerMinute : maxAnalyzePerMinute * 3;

        String clientIp = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
        String key = bucket + ":" + clientIp;
        long currentMinute = Instant.now().getEpochSecond() / 60;

        evictStaleEntriesIfNeeded(currentMinute);

        WindowCounter counter = counters.compute(key, (k, existing) -> {
            if (existing == null || existing.minute != currentMinute) {
                return new WindowCounter(currentMinute);
            }
            return existing;
        });

        int count = counter.hits.incrementAndGet();
        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, limit - count)));

        if (count > limit) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            ApiError err = ApiError.of(
                "RATE_LIMIT_EXCEEDED",
                "Too many requests. Please wait a moment and try again.",
                Map.of("retryAfterSeconds", 60)
            );
            response.getWriter().write(objectMapper.writeValueAsString(err));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private void evictStaleEntriesIfNeeded(long currentMinute) {
        if (counters.size() < MAX_COUNTER_KEYS) {
            return;
        }
        counters.entrySet().removeIf(entry -> entry.getValue().minute < currentMinute);
        if (counters.size() >= MAX_COUNTER_KEYS) {
            counters.keySet().stream().limit(counters.size() / 2).forEach(counters::remove);
        }
    }

    private static final class WindowCounter {
        final long minute;
        final AtomicInteger hits = new AtomicInteger(0);

        WindowCounter(long minute) {
            this.minute = minute;
        }
    }
}
