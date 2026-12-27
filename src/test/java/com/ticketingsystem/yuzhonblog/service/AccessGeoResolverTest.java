package com.ticketingsystem.yuzhonblog.service;
import com.ticketingsystem.yuzhonblog.config.AccessLogProperties;
import org.junit.jupiter.api.Test;
import java.nio.file.Path;
import static org.assertj.core.api.Assertions.assertThat;
class AccessGeoResolverTest {
    @Test void localAndReservedAddressesDoNotNeedAnyDatabase() throws Exception {
        try (var resolver = new AccessGeoResolver(new AccessLogProperties())) {
            assertThat(resolver.resolve("127.0.0.1").kind()).isEqualTo("LOCAL");
            assertThat(resolver.resolve("10.0.0.1").kind()).isEqualTo("LOCAL");
            assertThat(resolver.resolve("2001:db8::1").kind()).isEqualTo("RESERVED");
            assertThat(resolver.resolve("8.8.8.8").kind()).isEqualTo("UNKNOWN");
            assertThat(resolver.resolve("attacker.example.test").kind()).isEqualTo("UNKNOWN");
        }
    }
    @Test void invalidConfiguredDatabaseDoesNotBreakRequests() throws Exception {
        var props = new AccessLogProperties(); props.setGeoipV4("/not-present/region.xdb");
        try (var resolver = new AccessGeoResolver(props)) { assertThat(resolver.status().ipv4()).isFalse(); }
    }
    @Test void suppliedOfflineDatabasesSupportBothProtocols() throws Exception {
        String directory = System.getProperty("traffic.geoip.test.dir");
        org.junit.jupiter.api.Assumptions.assumeTrue(directory != null, "Optional real region dataset integration");
        var props = new AccessLogProperties();
        props.setGeoipV4(Path.of(directory, "ip2region_v4.xdb").toString()); props.setGeoipV6(Path.of(directory, "ip2region_v6.xdb").toString());
        try (var resolver = new AccessGeoResolver(props)) {
            assertThat(resolver.status().ipv4()).isTrue(); assertThat(resolver.status().ipv6()).isTrue();
            assertThat(resolver.resolve("8.8.8.8").location()).isNotBlank();
            assertThat(resolver.resolve("2001:4860:4860::8888").location()).isNotBlank();
        }
    }
}
