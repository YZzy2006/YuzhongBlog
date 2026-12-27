package com.ticketingsystem.yuzhonblog.dto.access;
import com.ticketingsystem.yuzhonblog.entity.AccessLog;
import java.time.Instant;
public record AccessLogResponse(Long id, Instant occurredAt, String siteHost, String ipAddress, String peerIp, String ipSource,
    String method, String path, int status, long durationMs, String referrerOrigin, String userAgent,
    String deviceType, String deviceModel, String os, String browser, String location, String locationKind) {
    public static AccessLogResponse from(AccessLog log) {
        return new AccessLogResponse(log.getId(), log.getOccurredAt(), log.getSiteHost(), log.getIpAddress(), log.getPeerIp(), log.getIpSource(),
            log.getRequestMethod(), log.getRequestPath(), log.getStatusCode(), log.getDurationMs(), log.getReferrerOrigin(), log.getUserAgent(),
            log.getDeviceType(), log.getDeviceModel(), log.getOsName(), log.getBrowserName(), log.getLocation(), log.getLocationKind());
    }
}
