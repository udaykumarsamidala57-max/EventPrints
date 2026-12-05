-- EventPrints schema (MySQL 8). Runs automatically at startup; safe to re-run.

CREATE TABLE IF NOT EXISTS ep_events (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(150) NOT NULL,
    event_date   DATE NULL,
    venue        VARCHAR(150) NULL,
    description  VARCHAR(1000) NULL,
    status       ENUM('ACTIVE','ARCHIVED') NOT NULL DEFAULT 'ACTIVE',
    created_by   VARCHAR(100) NOT NULL,
    created_at   DATETIME NOT NULL,
    updated_by   VARCHAR(100) NULL,
    updated_at   DATETIME NULL,
    INDEX idx_ep_events_date (event_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ep_artworks (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    event_id     INT NOT NULL,
    type         ENUM('POSTER','CERTIFICATE','BANNER','INVITATION','OTHER') NOT NULL,
    title        VARCHAR(150) NOT NULL,
    created_by   VARCHAR(100) NOT NULL,
    created_at   DATETIME NOT NULL,
    UNIQUE KEY uk_ep_artwork (event_id, type, title),
    CONSTRAINT fk_ep_artwork_event FOREIGN KEY (event_id) REFERENCES ep_events(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Every upload is a new version. Versions are never hard-deleted (audit trail).
-- The highest non-deleted version_no of an artwork is the one "Ready to Print".
CREATE TABLE IF NOT EXISTS ep_artwork_versions (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    artwork_id     INT NOT NULL,
    version_no     INT NOT NULL,
    original_name  VARCHAR(255) NOT NULL,
    stored_name    VARCHAR(80)  NOT NULL,
    content_type   VARCHAR(100) NOT NULL,
    size_bytes     BIGINT NOT NULL,
    sha256         CHAR(64) NOT NULL,
    remarks        VARCHAR(500) NULL,
    uploaded_by    VARCHAR(100) NOT NULL,
    uploaded_at    DATETIME NOT NULL,
    is_deleted     TINYINT(1) NOT NULL DEFAULT 0,
    deleted_by     VARCHAR(100) NULL,
    deleted_at     DATETIME NULL,
    UNIQUE KEY uk_ep_version (artwork_id, version_no),
    UNIQUE KEY uk_ep_stored (stored_name),
    CONSTRAINT fk_ep_version_artwork FOREIGN KEY (artwork_id) REFERENCES ep_artworks(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ep_audit_log (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(100) NOT NULL,
    action      VARCHAR(40)  NOT NULL,
    entity      VARCHAR(30)  NOT NULL,
    entity_id   BIGINT NULL,
    details     VARCHAR(500) NULL,
    ip          VARCHAR(45)  NULL,
    created_at  DATETIME NOT NULL,
    INDEX idx_ep_audit_entity (entity, entity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- One-time SSO nonces (prevents replay of a captured SSO link)
CREATE TABLE IF NOT EXISTS ep_sso_nonce (
    nonce       VARCHAR(64) PRIMARY KEY,
    expires_at  DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
