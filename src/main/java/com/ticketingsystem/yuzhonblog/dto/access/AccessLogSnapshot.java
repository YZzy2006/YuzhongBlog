package com.ticketingsystem.yuzhonblog.dto.access;

import com.ticketingsystem.yuzhonblog.security.IpExtractor;
import com.ticketingsystem.yuzhonblog.service.AccessMetadata;
import java.time.Instant;

public record AccessLogSnapshot(Instant occurredAt, String siteHost, String ipAddress, String peerIp,
        String ipSource, String requestMethod, String requestPath, int statusCode, long durationMs,
        String referrerOrigin, String userAgent, String modelHint) {
    public AccessLogSnapshot {
        if (occurredAt == null) throw new IllegalArgumentException("Missing event time");
        siteHost = AccessMetadata.clean(siteHost, 255);
        String ip = IpExtractor.normalizeLiteral(ipAddress), peer = IpExtractor.normalizeLiteral(peerIp);
        ipAddress = ip == null ? "unknown" : ip; peerIp = peer == null ? "unknown" : peer;
        ipSource = AccessMetadata.clean(ipSource, 32);
        requestMethod = AccessMetadata.clean(requestMethod, 16);
        requestPath = AccessMetadata.path(requestPath);
        statusCode = statusCode >= 100 && statusCode <= 599 ? statusCode : 500;
        durationMs = Math.max(0, durationMs);
        referrerOrigin = AccessMetadata.origin(referrerOrigin);
        userAgent = AccessMetadata.clean(userAgent, 512);
        modelHint = AccessMetadata.clean(modelHint, 128);
    }
}
