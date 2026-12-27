package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.config.AccessLogProperties;
import com.ticketingsystem.yuzhonblog.security.IpExtractor;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.lionsoul.ip2region.service.Config;
import org.lionsoul.ip2region.service.Ip2Region;
import org.lionsoul.ip2region.xdb.Searcher;
import org.springframework.stereotype.Service;
import java.net.InetAddress;
import java.util.*;

@Service
@Slf4j
public class AccessGeoResolver implements AutoCloseable {
    public record RegionInfo(String location, String kind) {}
    public record GeoStatus(boolean ipv4, boolean ipv6) {}
    private Ip2Region service;
    private boolean ipv4, ipv6;
    private final Map<String, RegionInfo> cache = new LinkedHashMap<>(512, .75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, RegionInfo> eldest) { return size() > 5000; }
    };
    public AccessGeoResolver(AccessLogProperties properties) {
        Config v4 = config(properties.getGeoipV4(), false), v6 = config(properties.getGeoipV6(), true);
        try {
            if (v4 != null || v6 != null) { service = Ip2Region.create(v4, v6); ipv4 = v4 != null; ipv6 = v6 != null; }
        } catch (Exception error) { log.warn("Offline access-region service could not initialize"); }
    }
    private Config config(String path, boolean v6) {
        if (path == null || path.isBlank()) return null;
        try {
            Searcher.verifyFromFile(path);
            var builder = Config.custom().setCachePolicy(Config.VIndexCache).setSearchers(1).setXdbPath(path);
            return v6 ? builder.asV6() : builder.asV4();
        } catch (Exception error) { log.warn("Offline {} region database unavailable", v6 ? "IPv6" : "IPv4"); return null; }
    }
    public GeoStatus status() { return new GeoStatus(ipv4, ipv6); }
    public synchronized RegionInfo resolve(String value) {
        String ip = IpExtractor.normalizeLiteral(value);
        if (ip == null) return new RegionInfo("", "UNKNOWN");
        if (cache.containsKey(ip)) return cache.get(ip);
        RegionInfo result = lookup(ip); cache.put(ip, result); return result;
    }
    private RegionInfo lookup(String ip) {
        try {
            // ip has already passed strict literal validation; this never resolves a hostname.
            InetAddress address = InetAddress.getByName(ip);
            if (address.isMulticastAddress()) return new RegionInfo("", "RESERVED");
            byte[] b = address.getAddress();
            if (address.isLoopbackAddress() || address.isAnyLocalAddress() || address.isLinkLocalAddress() || address.isSiteLocalAddress()
                    || (b.length == 16 && (b[0] & 0xfe) == 0xfc)
                    || (b.length == 4 && (b[0] & 255) == 100 && (b[1] & 255) >= 64 && (b[1] & 255) <= 127)) return new RegionInfo("", "LOCAL");
            if (b.length == 16 && (b[0] & 255) == 0x20 && (b[1] & 255) == 1 && (b[2] & 255) == 0x0d && (b[3] & 255) == 0xb8) return new RegionInfo("", "RESERVED");
            if (b.length == 4) {
                int a = b[0] & 255, c = b[1] & 255, d = b[2] & 255;
                if (a == 0 || a >= 240 || (a == 192 && c == 0 && (d == 0 || d == 2)) || (a == 198 && (c == 18 || c == 19 || c == 51 && d == 100)) || (a == 203 && c == 0 && d == 113)) return new RegionInfo("", "RESERVED");
            }
            if (service == null || (b.length == 4 ? !ipv4 : !ipv6)) return new RegionInfo("", "UNKNOWN");
            String region = service.search(ip);
            String location = region == null ? "" : String.join(" · ", Arrays.stream(region.split("\\|")).map(String::trim).filter(part -> !part.isEmpty() && !part.equals("0")).distinct().toList());
            return new RegionInfo(AccessMetadata.clean(location, 256), location.isEmpty() ? "UNKNOWN" : "PUBLIC");
        } catch (InterruptedException error) { Thread.currentThread().interrupt(); return new RegionInfo("", "UNKNOWN"); }
        catch (Exception error) { return new RegionInfo("", "UNKNOWN"); }
    }
    @Override @PreDestroy public void close() {
        if (service != null) try { service.close(1000); } catch (InterruptedException error) { Thread.currentThread().interrupt(); }
    }
}
