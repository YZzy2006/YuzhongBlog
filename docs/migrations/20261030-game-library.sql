-- Additive migration for the owner game library. Run in the blog database before the new JAR.
CREATE TABLE IF NOT EXISTS game_library_entry (
 id BIGINT NOT NULL AUTO_INCREMENT,
 created_at DATETIME(6) NULL, updated_at DATETIME(6) NULL,
 row_version BIGINT NOT NULL DEFAULT 0,
 source VARCHAR(16) NOT NULL DEFAULT 'MANUAL',
 steam_account_id VARCHAR(20) NULL, steam_app_id BIGINT NULL,
 steam_name VARCHAR(250) NULL,
 playtime_minutes BIGINT NULL, recent_playtime_minutes BIGINT NULL, last_played_at BIGINT NULL,
 missing_from_latest BIT(1) NOT NULL DEFAULT b'0', keep_when_missing BIT(1) NOT NULL DEFAULT b'0',
 display_name VARCHAR(250) NULL, cover_url VARCHAR(1024) NULL,
 platform VARCHAR(100) NULL, link_url VARCHAR(1024) NULL, note VARCHAR(2000) NULL, status VARCHAR(20) NULL,
 visible BIT(1) NOT NULL DEFAULT b'1', sort_order INT NOT NULL DEFAULT 0,
 PRIMARY KEY(id), UNIQUE KEY uk_game_steam_account_app(steam_account_id,steam_app_id),
 KEY idx_game_visibility_sort(visible,sort_order), KEY idx_game_source_account(source,steam_account_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS steam_library_config (
 id BIGINT NOT NULL,
 row_version BIGINT NOT NULL DEFAULT 0,
 steam_id VARCHAR(20) NULL, encrypted_key TEXT NULL,
 enabled BIT(1) NOT NULL DEFAULT b'0', interval_hours INT NOT NULL DEFAULT 6,
 settings_version BIGINT NOT NULL DEFAULT 0,
 last_attempt_at BIGINT NULL, last_success_at BIGINT NULL, next_allowed_at BIGINT NULL,
 sync_lease_until BIGINT NULL, sync_lease_token VARCHAR(36) NULL,
 last_error_code VARCHAR(48) NULL,
 PRIMARY KEY(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
-- Empty/disabled singleton; no account, key, or local games are imported.
INSERT INTO steam_library_config(id,row_version,enabled,interval_hours,settings_version)
SELECT 1,0,b'0',6,0 WHERE NOT EXISTS(SELECT 1 FROM steam_library_config WHERE id=1);
