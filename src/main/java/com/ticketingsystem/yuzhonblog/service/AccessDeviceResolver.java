package com.ticketingsystem.yuzhonblog.service;

import org.springframework.stereotype.Service;
import ua_parser.Parser;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class AccessDeviceResolver {
    public record DeviceInfo(String type, String model, String os, String browser) {}
    private final Parser parser = new Parser();
    private final Map<String, DeviceInfo> cache = new LinkedHashMap<>(256, .75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, DeviceInfo> eldest) { return size() > 2048; }
    };
    public synchronized DeviceInfo resolve(String raw, String hint) {
        String agent = AccessMetadata.clean(raw, 512), modelHint = AccessMetadata.clean(hint, 128);
        if (modelHint.startsWith("\"") && modelHint.endsWith("\"") && modelHint.length() >= 2) modelHint = modelHint.substring(1, modelHint.length() - 1);
        String key = agent + "\n" + modelHint;
        if (cache.containsKey(key)) return cache.get(key);
        var client = parser.parse(agent);
        String os = family(client.os.family), browser = family(client.userAgent.family);
        String lower = agent.toLowerCase(Locale.ROOT);
        String type = lower.matches(".*(bot|spider|crawler).*" ) ? "BOT"
                : lower.contains("ipad") || lower.contains("tablet") ? "TABLET"
                : lower.contains("mobile") || lower.contains("iphone") || lower.contains("android") ? "MOBILE"
                : !os.isEmpty() ? "PC" : "UNKNOWN";
        String model = modelHint.isBlank() ? family(client.device.family) : modelHint;
        if (model.equalsIgnoreCase("unknown") || model.equalsIgnoreCase("null") || model.equalsIgnoreCase("spider")) model = "";
        DeviceInfo result = new DeviceInfo(type, AccessMetadata.clean(model, 128), version(os, client.os.major), version(browser, client.userAgent.major));
        cache.put(key, result); return result;
    }
    private static String family(String value) { return value == null || value.equals("Other") ? "" : value; }
    private static String version(String family, String major) { return AccessMetadata.clean(family.isEmpty() ? "" : family + (major == null ? "" : " " + major), 128); }
}
