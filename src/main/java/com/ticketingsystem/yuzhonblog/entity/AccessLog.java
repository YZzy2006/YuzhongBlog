package com.ticketingsystem.yuzhonblog.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.Instant;
import java.time.LocalDate;

@Data
@Entity
@Table(name = "access_log", indexes = {
    @Index(name = "idx_access_time", columnList = "occurred_at"),
    @Index(name = "idx_access_ip_time", columnList = "ip_address,occurred_at"),
    @Index(name = "idx_access_status_time", columnList = "status_code,occurred_at"),
    @Index(name = "idx_access_site_day", columnList = "site_host,visit_date")
})
public class AccessLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Convert(converter = com.ticketingsystem.yuzhonblog.entity.converter.AccessInstantConverter.class)
    @Column(name = "occurred_at", nullable = false, columnDefinition = "bigint") private Instant occurredAt;
    @Column(name = "visit_date", nullable = false) private LocalDate visitDate;
    @Column(name = "site_host", length = 255, nullable = false) private String siteHost;
    @Column(name = "ip_address", length = 64, nullable = false) private String ipAddress;
    @Column(name = "peer_ip", length = 64, nullable = false) private String peerIp;
    @Column(name = "ip_source", length = 32, nullable = false) private String ipSource;
    @Column(name = "request_method", length = 16, nullable = false) private String requestMethod;
    @Column(name = "request_path", length = 512, nullable = false) private String requestPath;
    @Column(name = "status_code", nullable = false) private Integer statusCode;
    @Column(name = "duration_ms", nullable = false) private Long durationMs;
    @Column(name = "referrer_origin", length = 320, nullable = false) private String referrerOrigin;
    @Column(name = "user_agent", length = 512, nullable = false) private String userAgent;
    @Column(name = "device_type", length = 16, nullable = false) private String deviceType;
    @Column(name = "device_model", length = 128, nullable = false) private String deviceModel;
    @Column(name = "os_name", length = 128, nullable = false) private String osName;
    @Column(name = "browser_name", length = 128, nullable = false) private String browserName;
    @Column(length = 256, nullable = false) private String location;
    @Column(name = "location_kind", length = 16, nullable = false) private String locationKind;
}
