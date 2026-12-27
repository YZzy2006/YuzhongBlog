package com.ticketingsystem.yuzhonblog.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import static org.assertj.core.api.Assertions.assertThat;

class IpExtractorTest {
    private final IpExtractor extractor = new IpExtractor();
    private MockHttpServletRequest request(String peer) {
        var request = new MockHttpServletRequest(); request.setRemoteAddr(peer); return request;
    }
    @Test void untrustedPeerCannotChooseItsIp() {
        var req = request("8.8.8.8"); req.addHeader("X-Real-IP", "1.1.1.1");
        assertThat(extractor.extractClientIp(req)).isEqualTo("8.8.8.8");
    }
    @Test void trustedProxyUsesValidRealIp() {
        var req = request("127.0.0.1"); req.addHeader("X-Real-IP", "1.1.1.1");
        assertThat(extractor.extractClientIp(req)).isEqualTo("1.1.1.1");
    }
    @Test void forwardedChainStartsAtTheTrustedEnd() {
        var req = request("127.0.0.1"); req.addHeader("X-Forwarded-For", "1.1.1.1, 8.8.8.8");
        assertThat(extractor.extractClientIp(req)).isEqualTo("8.8.8.8");
    }
    @Test void trustedIntermediateProxyIsSkipped() {
        var req = request("127.0.0.1"); req.addHeader("X-Forwarded-For", "1.1.1.1, 10.0.0.5");
        assertThat(extractor.extractClientIp(req)).isEqualTo("1.1.1.1");
    }
    @Test void invalidForwardedLiteralFallsBackToPeer() {
        var req = request("127.0.0.1"); req.addHeader("X-Real-IP", "attacker.example.test");
        req.addHeader("X-Forwarded-For", "1.1.1.1, not-an-ip");
        assertThat(extractor.extractClientIp(req)).isEqualTo("127.0.0.1");
    }
    @Test void literalsAreValidatedWithoutAcceptingHostnamesOrPorts() {
        assertThat(IpExtractor.normalizeLiteral("example.com")).isNull();
        assertThat(IpExtractor.normalizeLiteral("999.1.2.3")).isNull();
        assertThat(IpExtractor.normalizeLiteral("1.2.3.4:8080")).isNull();
        assertThat(IpExtractor.normalizeLiteral("::ffff:127.0.0.1")).isEqualTo("127.0.0.1");
        assertThat(IpExtractor.normalizeLiteral("2001:db8::1")).contains(":");
    }
    @Test void validIpv6TextKeepsExistingLikeAndSessionKeysStable() {
        var req=request("127.0.0.1");req.addHeader("X-Real-IP","2001:db8::1");
        assertThat(extractor.extractClientIp(req)).isEqualTo("2001:db8::1");
        assertThat(IpExtractor.normalizeLiteral(extractor.extractClientIp(req))).isEqualTo("2001:db8:0:0:0:0:0:1");
    }
}
