package com.ticketingsystem.yuzhonblog.entity;
import jakarta.persistence.*;
import lombok.Data;

@Data @Entity @Table(name="steam_library_config")
public class SteamLibraryConfig {
    @Id private Long id=1L;
    @Version @Column(name="row_version",nullable=false) private long rowVersion;
    @Column(name="steam_id",length=20) private String steamId;
    @Column(name="encrypted_key",columnDefinition="TEXT") private String encryptedKey;
    @Column(nullable=false) private boolean enabled;
    @Column(name="interval_hours",nullable=false) private int intervalHours=6;
    @Column(name="settings_version",nullable=false) private long settingsVersion;
    @Column(name="last_attempt_at") private Long lastAttemptAt;
    @Column(name="last_success_at") private Long lastSuccessAt;
    @Column(name="next_allowed_at") private Long nextAllowedAt;
    @Column(name="sync_lease_until") private Long syncLeaseUntil;
    @Column(name="sync_lease_token",length=36) private String syncLeaseToken;
    @Column(name="last_error_code",length=48) private String lastErrorCode;
}
