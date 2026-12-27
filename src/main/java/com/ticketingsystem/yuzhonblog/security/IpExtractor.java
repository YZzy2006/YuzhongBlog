package com.ticketingsystem.yuzhonblog.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.List;

/** Proxy headers are only accepted from configured trusted peers. No hostname lookups. */
@Component
public class IpExtractor {
    @Value("${app.trusted-proxies:127.0.0.1,::1,10.0.0.0/8,172.16.0.0/12,192.168.0.0/16}")
    private List<String> trustedProxies = List.of("127.0.0.1", "::1", "10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16");

    public record ClientIp(String ip, String peer, String source) {}

    public String extractClientIp(HttpServletRequest request) { return resolve(request).ip(); }

    public ClientIp resolve(HttpServletRequest request) {
        String rawPeer = request.getRemoteAddr();
        String peer = normalizeLiteral(rawPeer) == null ? null : rawPeer.trim();
        if (peer == null) return new ClientIp("unknown", "unknown", "DIRECT");
        if (!isTrustedProxy(peer)) return new ClientIp(peer, peer, "DIRECT");
        for (String header : List.of("X-Real-IP", "CF-Connecting-IP")) {
            String raw = request.getHeader(header);
            if (normalizeLiteral(raw) != null) return new ClientIp(raw.trim(), peer, header);
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && forwarded.length() <= 2048) {
            String[] chain = forwarded.split(",", -1);
            if (chain.length <= 32) {
                String value = peer;
                for (int i = chain.length - 1; i >= 0; i--) {
                    value = chain[i].trim();
                    if (normalizeLiteral(value) == null) return new ClientIp(peer, peer, "DIRECT");
                    if (!isTrustedProxy(value)) return new ClientIp(value, peer, "X-Forwarded-For");
                }
                return new ClientIp(value, peer, "X-Forwarded-For");
            }
        }
        return new ClientIp(peer, peer, "DIRECT");
    }

    public static String normalizeLiteral(String input) {
        InetAddress address = literal(input);
        return address == null ? null : address.getHostAddress();
    }

    private static InetAddress literal(String input) {
        if (input == null || input.length() > 64) return null;
        String value = input.trim();
        try {
            if (value.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) {
                String[] parts = value.split("\\."); byte[] bytes = new byte[4];
                for (int i = 0; i < 4; i++) {
                    int number = Integer.parseInt(parts[i]);
                    if (number > 255) return null;
                    bytes[i] = (byte) number;
                }
                return InetAddress.getByAddress(bytes);
            }
            // A colon and this alphabet force the JDK's IPv6 literal parser, never DNS.
            if (value.contains(":") && value.matches("[0-9a-fA-F:.]+")) return InetAddress.getByName(value);
        } catch (Exception ignored) { }
        return null;
    }

    private boolean isTrustedProxy(String value) {
        InetAddress address = literal(value);
        if (address == null) return false;
        for (String entry : trustedProxies) {
            String[] parts = entry.trim().split("/", -1);
            InetAddress network = literal(parts[0]);
            if (network == null) continue;
            byte[] bytes = address.getAddress(), base = network.getAddress();
            if (bytes.length != base.length) continue;
            if (parts.length == 1 && Arrays.equals(bytes, base)) return true;
            if (parts.length != 2) continue;
            try {
                int prefix = Integer.parseInt(parts[1]);
                if (prefix < 0 || prefix > bytes.length * 8) continue;
                boolean matches = true;
                for (int bit = 0; bit < prefix; bit++) {
                    int mask = 1 << (7 - bit % 8);
                    if ((bytes[bit / 8] & mask) != (base[bit / 8] & mask)) { matches = false; break; }
                }
                if (matches) return true;
            } catch (NumberFormatException ignored) { }
        }
        return false;
    }
}
