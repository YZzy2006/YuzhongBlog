package com.ticketingsystem.yuzhonblog.service;

import java.net.URI;
import java.util.regex.Pattern;

public final class AccessMetadata {
    private static final Pattern CONTROLS = Pattern.compile("[\\p{Cntrl}\\p{Cf}]");
    private AccessMetadata() {}
    public static String clean(String value, int limit) {
        if (value == null) return "";
        String clipped = value.substring(0, Math.min(value.length(), limit));
        if (!clipped.isEmpty() && Character.isHighSurrogate(clipped.charAt(clipped.length() - 1))) clipped = clipped.substring(0, clipped.length() - 1);
        return CONTROLS.matcher(clipped).replaceAll(" ").trim();
    }
    public static String path(String value) {
        if (value == null) return "/";
        int query = value.indexOf('?');
        return clean(query < 0 ? value : value.substring(0, query), 512);
    }
    public static String origin(String value) {
        try {
            URI uri = URI.create(clean(value, 2048));
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())) || uri.getHost() == null) return "";
            return clean(new URI(uri.getScheme(), null, uri.getHost(), uri.getPort(), null, null, null).toASCIIString(), 320);
        } catch (Exception ignored) { return ""; }
    }
}
