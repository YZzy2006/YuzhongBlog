-- Application request records. Apply once to the selected production database before the new JAR.
-- Idempotent: does not modify existing business tables or import local data.
CREATE TABLE IF NOT EXISTS access_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  occurred_at BIGINT NOT NULL COMMENT 'UTC epoch milliseconds',
  visit_date DATE NOT NULL,
  site_host VARCHAR(255) NOT NULL,
  ip_address VARCHAR(64) NOT NULL,
  peer_ip VARCHAR(64) NOT NULL,
  ip_source VARCHAR(32) NOT NULL,
  request_method VARCHAR(16) NOT NULL,
  request_path VARCHAR(512) NOT NULL,
  status_code INT NOT NULL,
  duration_ms BIGINT NOT NULL,
  referrer_origin VARCHAR(320) NOT NULL,
  user_agent VARCHAR(512) NOT NULL,
  device_type VARCHAR(16) NOT NULL,
  device_model VARCHAR(128) NOT NULL,
  os_name VARCHAR(128) NOT NULL,
  browser_name VARCHAR(128) NOT NULL,
  location VARCHAR(256) NOT NULL,
  location_kind VARCHAR(16) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_access_time (occurred_at),
  KEY idx_access_ip_time (ip_address, occurred_at),
  KEY idx_access_status_time (status_code, occurred_at),
  KEY idx_access_site_day (site_host, visit_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
