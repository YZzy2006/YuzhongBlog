package com.ticketingsystem.yuzhonblog.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class LoginRateLimiterTest {
    private LoginRateLimiter rateLimiter;
    private FilterChain filterChain;

    @BeforeEach
    void setUp() {
        IpExtractor extractor = new IpExtractor();
        // This unit test has no Spring @Value injection or trusted reverse proxy.
        ReflectionTestUtils.setField(extractor, "trustedProxies", List.of());
        rateLimiter = new LoginRateLimiter(extractor);
        filterChain = mock(FilterChain.class);
    }

    @Test
    void doFilter_NonLoginRequest_PassesThrough() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/articles");
        var response = new MockHttpServletResponse();
        rateLimiter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(request, response);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void doFilter_LoginRequestUnderLimit_PassesThrough() throws Exception {
        var request = request("10.0.0.1", "/admin/auth/login");
        var response = new MockHttpServletResponse();
        for (int i = 0; i < 3; i++) rateLimiter.doFilterInternal(request, response, filterChain);
        verify(filterChain, times(3)).doFilter(request, response);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/admin/auth/login", "/admin/auth/refresh", "/admin/phone/request-code", "/admin/phone/login"})
    void doFilter_LoginRequestOverLimit_Returns429(String endpoint) throws Exception {
        var request = request("10.0.0.1", endpoint);
        for (int i = 0; i < 5; i++) rateLimiter.doFilterInternal(request, new MockHttpServletResponse(), filterChain);
        for (int i = 0; i < 3; i++) {
            var response = new MockHttpServletResponse();
            rateLimiter.doFilterInternal(request, response, filterChain);
            assertThat(response.getStatus()).isEqualTo(429);
            var body = new ObjectMapper().readTree(response.getContentAsString());
            assertThat(body.path("code").asInt()).isEqualTo(429);
            assertThat(body.path("message").asText()).contains("1分钟");
            assertThat(body.path("data").isNull()).isTrue();
        }
        verify(filterChain, times(5)).doFilter(eq(request), any());
    }

    @Test
    void doFilter_DifferentIPsHaveSeparateLimits() throws Exception {
        var requestA = request("10.0.0.2", "/admin/auth/login");
        for (int i = 0; i < 5; i++) rateLimiter.doFilterInternal(requestA, new MockHttpServletResponse(), filterChain);
        var rejected = new MockHttpServletResponse();
        rateLimiter.doFilterInternal(requestA, rejected, filterChain);
        assertThat(rejected.getStatus()).isEqualTo(429);
        var requestB = request("10.0.0.3", "/admin/auth/login");
        var accepted = new MockHttpServletResponse();
        rateLimiter.doFilterInternal(requestB, accepted, filterChain);
        verify(filterChain).doFilter(requestB, accepted);
        assertThat(accepted.getStatus()).isEqualTo(200);
    }

    @Test
    void doFilter_NonPostLoginRequest_PassesThrough() throws Exception {
        var request = new MockHttpServletRequest("GET", "/admin/auth/login");
        var response = new MockHttpServletResponse();
        rateLimiter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilter_ExpiredWindow_AllowsNewAttempts() throws Exception {
        var request = request("10.0.0.1", "/admin/auth/login");
        for (int i = 0; i < 5; i++) rateLimiter.doFilterInternal(request, new MockHttpServletResponse(), filterChain);
        var attempts = (java.util.Map<?, ?>) ReflectionTestUtils.getField(rateLimiter, "attempts");
        ReflectionTestUtils.setField(attempts.get("10.0.0.1"), "windowStart", System.currentTimeMillis() - 61_000);
        var response = new MockHttpServletResponse();
        rateLimiter.doFilterInternal(request, response, filterChain);
        assertThat(response.getStatus()).isEqualTo(200);
        verify(filterChain, times(6)).doFilter(eq(request), any());
    }

    @Test
    void doFilter_ConcurrentSameIP_AllowsExactlyFiveRequests() throws Exception {
        int clients = 20;
        var executor = Executors.newFixedThreadPool(clients);
        var ready = new CountDownLatch(clients);
        var start = new CountDownLatch(1);
        var forwarded = new AtomicInteger();
        FilterChain chain = (request, response) -> forwarded.incrementAndGet();
        List<Future<Integer>> results = new ArrayList<>();
        try {
            for (int i = 0; i < clients; i++) results.add(executor.submit(() -> {
                var request = request("10.0.0.1", "/admin/auth/login");
                var response = new MockHttpServletResponse();
                ready.countDown();
                if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Start gate timed out");
                rateLimiter.doFilterInternal(request, response, chain);
                return response.getStatus();
            }));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (var result : results) statuses.add(result.get(5, TimeUnit.SECONDS));
            assertThat(forwarded.get()).isEqualTo(5);
            assertThat(statuses.stream().filter(status -> status == 429).count()).isEqualTo(15);
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private MockHttpServletRequest request(String ip, String endpoint) {
        var request = new MockHttpServletRequest("POST", endpoint);
        request.setRemoteAddr(ip);
        return request;
    }
}
