package com.ticketingsystem.yuzhonblog.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketingsystem.yuzhonblog.common.ApiResponse;
import com.ticketingsystem.yuzhonblog.common.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class ApiRateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_REQUESTS = 300;
    private static final long WINDOW_MS = 60_000; // 1 minute

    /** 仅订阅接口严格限流：攻击者能刷订阅轰炸任意邮箱（发确认邮件）。其他接口有 token/确认码保护或只读，全局 300 兜底即可 */
    private static final int MAX_SUBSCRIPTION_REQUESTS = 10;
    private static final long SUBSCRIPTION_WINDOW_MS = 60_000;

    private final ConcurrentHashMap<String, AttemptInfo> attempts = new ConcurrentHashMap<>();
    private volatile long lastCleanup = System.currentTimeMillis();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final IpExtractor ipExtractor;

    public ApiRateLimitFilter(IpExtractor ipExtractor) {
        this.ipExtractor = ipExtractor;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String uri = request.getRequestURI();

        // Only apply to /api/ endpoints (not /admin/ which has its own auth)
        if (!uri.startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }

        // Skip AI endpoints (they have their own rate limiter)
        if (uri.startsWith("/api/ai/")) {
            filterChain.doFilter(request, response);
            return;
        }

        cleanupExpiredEntries();

        // 仅订阅接口（POST）严格限流防刷；confirm/status/count/unsubscribe 等有 token/确认码保护或只读，走全局 300 兜底
        // （confirm 若也限流，QQ 邮件 APP 预取与用户确认可能同 IP，会误伤）
        boolean isSubscribe = uri.equals("/api/subscription") || uri.startsWith("/api/subscription?");
        int max = isSubscribe ? MAX_SUBSCRIPTION_REQUESTS : MAX_REQUESTS;
        long window = isSubscribe ? SUBSCRIPTION_WINDOW_MS : WINDOW_MS;

        // 按 "IP + 接口类别" 分组计数：订阅与 confirm 等互不影响，避免 confirm 的请求抬高订阅计数
        String clientIp = extractIp(request);
        String bucket = isSubscribe ? clientIp + ":sub" : clientIp + ":api";
        AttemptInfo info = attempts.compute(bucket, (key, existing) -> {
            if (existing == null || System.currentTimeMillis() - existing.windowStart > window) {
                return new AttemptInfo();
            }
            return existing;
        });

        int current = info.count.incrementAndGet();
        if (isSubscribe) {
            log.info("[限流诊断] {} 订阅请求 ip={} count={}", request.getMethod(), clientIp, current);
        }
        if (current > max) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(objectMapper.writeValueAsString(
                    ApiResponse.error(ErrorCode.RATE_LIMITED.getCode(), ErrorCode.RATE_LIMITED.getMessage())));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void cleanupExpiredEntries() {
        long now = System.currentTimeMillis();
        if (now - lastCleanup < 300_000) return;
        lastCleanup = now;
        attempts.entrySet().removeIf(entry -> now - entry.getValue().windowStart > WINDOW_MS);
    }

    private String extractIp(HttpServletRequest request) {
        return ipExtractor.extractClientIp(request);
    }

    private static class AttemptInfo {
        final AtomicInteger count = new AtomicInteger(0);
        final long windowStart = System.currentTimeMillis();
    }
}
