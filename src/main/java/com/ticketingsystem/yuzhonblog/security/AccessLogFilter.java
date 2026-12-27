package com.ticketingsystem.yuzhonblog.security;

import com.ticketingsystem.yuzhonblog.config.AccessLogProperties;
import com.ticketingsystem.yuzhonblog.dto.access.AccessLogSnapshot;
import com.ticketingsystem.yuzhonblog.service.AccessLogCollector;
import com.ticketingsystem.yuzhonblog.service.AccessMetadata;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class AccessLogFilter extends OncePerRequestFilter {
    private final AccessLogProperties properties;
    private final AccessLogCollector collector;
    private final IpExtractor ips;
    private final String site;
    private record Capture(Instant time, long started, IpExtractor.ClientIp ip, String method, String path, String referer, String agent, String model) {}
    public AccessLogFilter(AccessLogProperties properties, AccessLogCollector collector, IpExtractor ips, @Value("${app.site-url:}") String siteUrl) {
        this.properties = properties; this.collector = collector; this.ips = ips;
        String host;
        try { host = URI.create(siteUrl).getHost(); } catch (Exception ignored) { host = null; }
        site = host == null ? "application" : AccessMetadata.clean(host, 255);
    }
    @Override protected boolean shouldNotFilter(HttpServletRequest request) { return !properties.isEnabled() || request.getDispatcherType() == DispatcherType.ERROR || request.getDispatcherType() == DispatcherType.ASYNC; }
    @Override protected boolean shouldNotFilterAsyncDispatch() { return true; }
    @Override protected boolean shouldNotFilterErrorDispatch() { return true; }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        Capture captured;
        try {
            captured = new Capture(Instant.now(), System.nanoTime(), ips.resolve(request), AccessMetadata.clean(request.getMethod(), 16),
                AccessMetadata.path(request.getRequestURI()), AccessMetadata.origin(request.getHeader("Referer")),
                AccessMetadata.clean(request.getHeader("User-Agent"), 512), AccessMetadata.clean(request.getHeader("Sec-CH-UA-Model"), 128));
        } catch (RuntimeException error) { collector.discard(); chain.doFilter(request, response); return; }
        AtomicBoolean emitted = new AtomicBoolean();
        IntConsumer emit = status -> {
            if (!emitted.compareAndSet(false, true) || !shouldStore(captured.path(), status)) return;
            try {
                collector.offer(new AccessLogSnapshot(captured.time(), site, captured.ip().ip(), captured.ip().peer(), captured.ip().source(),
                    captured.method(), captured.path(), status, Math.max(0, (System.nanoTime() - captured.started()) / 1_000_000), captured.referer(), captured.agent(), captured.model()));
            } catch (RuntimeException error) { collector.discard(); }
        };
        try { chain.doFilter(request, response); }
        catch (IOException | ServletException | RuntimeException | Error error) { emit.accept(500); throw error; }
        finally {
            if (!emitted.get()) {
                if (request.isAsyncStarted()) {
                    try {
                        request.getAsyncContext().addListener(new AsyncListener() {
                            private final AtomicInteger failure = new AtomicInteger();
                            public void onComplete(AsyncEvent event) {
                                int status = response.getStatus();
                                if (!response.isCommitted() && status < 400 && failure.get() > 0) status = failure.get();
                                emit.accept(status);
                            }
                            public void onError(AsyncEvent event) { failure.set(500); }
                            public void onTimeout(AsyncEvent event) { failure.set(503); }
                            public void onStartAsync(AsyncEvent event) { event.getAsyncContext().addListener(this); }
                        });
                    } catch (IllegalStateException alreadyCompleted) { emit.accept(response.getStatus()); }
                } else emit.accept(response.getStatus());
            }
        }
    }
    private boolean shouldStore(String path, int status) {
        if (status >= 400) return true;
        if (path.equals("/admin") || path.startsWith("/admin/")) return false;
        for (String prefix : new String[] {"/assets/", "/pets/", "/icons/", "/vendor/", "/webjars/"}) if (path.startsWith(prefix)) return false;
        return !path.equals("/favicon.ico") && !path.equals("/favicon.svg") && !path.equals("/robots.txt") && !path.equals("/actuator/health");
    }
}
