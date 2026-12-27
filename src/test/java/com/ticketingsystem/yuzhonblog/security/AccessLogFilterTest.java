package com.ticketingsystem.yuzhonblog.security;
import com.ticketingsystem.yuzhonblog.config.AccessLogProperties;
import com.ticketingsystem.yuzhonblog.dto.access.AccessLogSnapshot;
import com.ticketingsystem.yuzhonblog.service.AccessLogCollector;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import jakarta.servlet.ServletException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccessLogFilterTest {
    private final AccessLogCollector collector = mock(AccessLogCollector.class);
    private final AccessLogFilter filter = new AccessLogFilter(new AccessLogProperties(), collector, new IpExtractor(), "https://site.example.test");
    private MockHttpServletRequest request(String path) { var req = new MockHttpServletRequest("GET", path); req.setRemoteAddr("127.0.0.1"); return req; }
    private AccessLogSnapshot captured() { var value = ArgumentCaptor.forClass(AccessLogSnapshot.class); verify(collector).offer(value.capture()); return value.getValue(); }
    @Test void capturesStatusAndWhitelistedMetadataWithoutCredentials() throws Exception {
        var req = request("/api/test?token=private-query");req.addHeader("Authorization","Bearer private-token");req.addHeader("Cookie","private-cookie");req.addHeader("Referer","https://user:pass@source.test/path?secret=value");
        req.setContent("password=private-body".getBytes());var response=new MockHttpServletResponse();
        filter.doFilter(req,response,(a,b)->((jakarta.servlet.http.HttpServletResponse)b).setStatus(429));
        var value=captured();assertThat(value.statusCode()).isEqualTo(429);assertThat(value.requestPath()).isEqualTo("/api/test");assertThat(value.referrerOrigin()).isEqualTo("https://source.test");
        assertThat(value.toString()).doesNotContain("private-token","private-cookie","private-query","private-body","user:pass");
    }
    @Test void skipsSuccessfulAdminAndStaticButKeepsTheirErrors() throws Exception {
        filter.doFilter(request("/admin/traffic/logs"),new MockHttpServletResponse(),(a,b)->{});
        filter.doFilter(request("/assets/app.js"),new MockHttpServletResponse(),(a,b)->{});
        verifyNoInteractions(collector);
        filter.doFilter(request("/admin/auth/login"),new MockHttpServletResponse(),(a,b)->((jakarta.servlet.http.HttpServletResponse)b).setStatus(401));
        assertThat(captured().statusCode()).isEqualTo(401);
    }
    @Test void unexpectedExceptionIsRecordedAs500AndRethrown() {
        assertThatThrownBy(()->filter.doFilter(request("/api/test"),new MockHttpServletResponse(),(a,b)->{throw new ServletException("failure");})).isInstanceOf(ServletException.class);
        assertThat(captured().statusCode()).isEqualTo(500);
    }
    @Test void asyncResponseIsRecordedOnceAtCompletion() throws Exception {
        var req=request("/api/stream");req.setAsyncSupported(true);var res=new MockHttpServletResponse();
        filter.doFilter(req,res,(a,b)->{a.startAsync(a,b);});
        verifyNoInteractions(collector);res.setStatus(202);req.getAsyncContext().complete();assertThat(captured().statusCode()).isEqualTo(202);
    }
    @Test void collectorFailureDoesNotBreakTheUserResponse() throws Exception {
        when(collector.offer(any())).thenThrow(new IllegalStateException("queue"));var res=new MockHttpServletResponse();
        assertThatCode(()->filter.doFilter(request("/api/test"),res,(a,b)->{})).doesNotThrowAnyException();assertThat(res.getStatus()).isEqualTo(200);
    }
    @Test void disabledFilterDoesNotRecord() throws Exception {
        var props=new AccessLogProperties();props.setEnabled(false);var disabled=new AccessLogFilter(props,collector,new IpExtractor(),"https://test.invalid");
        disabled.doFilter(request("/api/test"),new MockHttpServletResponse(),(a,b)->{});verifyNoInteractions(collector);
    }
    @Test void asyncErrorUses500WithoutDuplicateCompletionRecords() throws Exception {
        var req=request("/api/stream");req.setAsyncSupported(true);var res=new MockHttpServletResponse();
        filter.doFilter(req,res,(a,b)->a.startAsync(a,b));
        var context=(org.springframework.mock.web.MockAsyncContext)req.getAsyncContext();
        for(var listener:context.getListeners())listener.onError(new jakarta.servlet.AsyncEvent(context,req,res,new IllegalStateException("failure")));
        context.complete();assertThat(captured().statusCode()).isEqualTo(500);
    }
    @Test void committedStreamingResponseKeepsItsActualStatusOnTimeout() throws Exception {
        var req=request("/api/stream");req.setAsyncSupported(true);var res=new MockHttpServletResponse();
        filter.doFilter(req,res,(a,b)->a.startAsync(a,b));res.setCommitted(true);
        var context=(org.springframework.mock.web.MockAsyncContext)req.getAsyncContext();
        for(var listener:context.getListeners())listener.onTimeout(new jakarta.servlet.AsyncEvent(context,req,res));
        context.complete();assertThat(captured().statusCode()).isEqualTo(200);
    }
    @Test void errorDispatchDoesNotCreateASecondEvent() throws Exception {
        var req=request("/api/test");var res=new MockHttpServletResponse();
        assertThatThrownBy(()->filter.doFilter(req,res,(a,b)->{throw new ServletException("failure");})).isInstanceOf(ServletException.class);
        req.setDispatcherType(jakarta.servlet.DispatcherType.ERROR);
        filter.doFilter(req,res,(a,b)->((jakarta.servlet.http.HttpServletResponse)b).setStatus(500));assertThat(captured().statusCode()).isEqualTo(500);
    }
}
