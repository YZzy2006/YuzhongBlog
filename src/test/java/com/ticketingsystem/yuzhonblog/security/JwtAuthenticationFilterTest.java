package com.ticketingsystem.yuzhonblog.security;

import com.ticketingsystem.yuzhonblog.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {
    @Mock private JwtUtil jwtUtil;
    @Mock private SessionStore sessionStore;
    @Mock private FilterChain filterChain;
    private JwtAuthenticationFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(jwtUtil, sessionStore);
        request = new MockHttpServletRequest("GET", "/admin/articles");
        response = new MockHttpServletResponse();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void clearContext() { SecurityContextHolder.clearContext(); }

    @Test
    void doFilter_NoAuthHeader_CallsFilterChainWithoutAuthentication() throws Exception {
        filter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(jwtUtil, sessionStore);
    }

    @Test
    void doFilter_ValidAccessToken_SetsAuthenticationWithCorrectUsername() throws Exception {
        request.addHeader("Authorization", "Bearer access-token");
        when(jwtUtil.parseClaims("access-token")).thenReturn(claims("access"));
        when(sessionStore.getTokenInfo(1L)).thenReturn(session("access-token"));
        filter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(request, response);
        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth.getName()).isEqualTo("admin");
        assertThat(auth.getAuthorities()).extracting("authority").containsExactlyInAnyOrder("ROLE_SUPER_ADMIN", "PERM_all");
        verify(jwtUtil, times(1)).parseClaims("access-token");
        verifyNoMoreInteractions(jwtUtil);
    }

    @Test
    void doFilter_InvalidToken_Returns401WithoutAuthentication() throws Exception {
        request.addHeader("Authorization", "Bearer invalid-token");
        when(jwtUtil.parseClaims("invalid-token")).thenThrow(new JwtException("Invalid signature"));
        filter.doFilterInternal(request, response, filterChain);
        assertRejected(401);
        verifyNoInteractions(sessionStore);
    }

    @Test
    void doFilter_RefreshTokenUsedAsAccess_Returns401WithoutAuthentication() throws Exception {
        request.addHeader("Authorization", "Bearer refresh-token");
        when(jwtUtil.parseClaims("refresh-token")).thenReturn(claims("refresh"));
        filter.doFilterInternal(request, response, filterChain);
        assertRejected(401);
        verifyNoInteractions(sessionStore);
    }

    @Test
    void doFilter_AuthHeaderWithoutBearerPrefix_NoAuthenticationSet() throws Exception {
        request.addHeader("Authorization", "Token some-token-value");
        filter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(jwtUtil, sessionStore);
    }

    @Test
    void doFilter_NoSession_Returns401() throws Exception {
        request.addHeader("Authorization", "Bearer access-token");
        when(jwtUtil.parseClaims("access-token")).thenReturn(claims("access"));
        filter.doFilterInternal(request, response, filterChain);
        assertRejected(401);
    }

    @Test
    void doFilter_ConflictingSession_Returns409() throws Exception {
        request.addHeader("Authorization", "Bearer access-token");
        when(jwtUtil.parseClaims("access-token")).thenReturn(claims("access"));
        when(sessionStore.getTokenInfo(1L)).thenReturn(session("another-access-token"));
        filter.doFilterInternal(request, response, filterChain);
        assertRejected(409);
    }

    @Test
    void doFilter_MissingUserId_Returns401() throws Exception {
        request.addHeader("Authorization", "Bearer access-token");
        when(jwtUtil.parseClaims("access-token")).thenReturn(Jwts.claims().add("type", "access").build());
        filter.doFilterInternal(request, response, filterChain);
        assertRejected(401);
        verifyNoInteractions(sessionStore);
    }

    private Claims claims(String type) {
        return Jwts.claims().subject("admin").add("type", type).add("userId", 1L)
                .add("role", "super_admin").add("permissions", List.of("all")).build();
    }

    private SessionStore.SessionData session(String token) {
        return new SessionStore.SessionData(token, "refresh", "test", "now", 0L, "", "");
    }

    private void assertRejected(int status) {
        assertThat(response.getStatus()).isEqualTo(status);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(filterChain);
    }
}
