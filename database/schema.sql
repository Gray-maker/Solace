-- =============================================================================
-- MWUS - Mental Wellness Upkeep System: database schema (MySQL 8)
-- Run once:   mysql -u root -p < database/schema.sql
-- WARNING: this script does NOT drop anything, so it is safe to re-run.
-- =============================================================================
CREATE DATABASE IF NOT EXISTS mwus_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE mwus_db;

-- ---------------------------------------------------------------- users
CREATE TABLE IF NOT EXISTS users (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    full_name        VARCHAR(100) NOT NULL,
    email            VARCHAR(255) NOT NULL,
    password_hash    VARCHAR(100) NOT NULL,           -- BCrypt hash, never plaintext
    role             VARCHAR(20)  NOT NULL DEFAULT 'STUDENT',
    account_status   VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    anonymous_alias  VARCHAR(50)  NOT NULL,           -- public pseudonym used in peer support
    created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email),
    UNIQUE KEY uk_users_alias (anonymous_alias),
    CONSTRAINT chk_users_role   CHECK (role IN ('STUDENT', 'ADMIN')),
    CONSTRAINT chk_users_status CHECK (account_status IN ('ACTIVE', 'SUSPENDED'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------- mood_entries
CREATE TABLE IF NOT EXISTS mood_entries (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    mood         VARCHAR(20)  NOT NULL,
    description  VARCHAR(1000) NULL,
    recorded_at  DATETIME(6)  NOT NULL,
    created_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_mood_user_time (user_id, recorded_at),
    CONSTRAINT fk_mood_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_mood_value CHECK (mood IN ('VERY_HAPPY','HAPPY','NEUTRAL','SAD','ANXIOUS','STRESSED','ANGRY','TIRED'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------- journal_entries
CREATE TABLE IF NOT EXISTS journal_entries (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL,
    title       VARCHAR(150) NOT NULL,
    content     TEXT         NOT NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_journal_user_created (user_id, created_at),
    CONSTRAINT fk_journal_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------- peer_posts
CREATE TABLE IF NOT EXISTS peer_posts (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    user_id          BIGINT       NOT NULL,           -- kept for moderation/security, never shown publicly
    anonymous_alias  VARCHAR(50)  NOT NULL,           -- alias at the time of posting
    title            VARCHAR(150) NOT NULL,
    content          VARCHAR(5000) NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_posts_status_created (status, created_at),
    KEY idx_posts_user (user_id),
    CONSTRAINT fk_posts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_posts_status CHECK (status IN ('ACTIVE', 'HIDDEN'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------- peer_replies
CREATE TABLE IF NOT EXISTS peer_replies (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    post_id          BIGINT       NOT NULL,
    user_id          BIGINT       NOT NULL,
    anonymous_alias  VARCHAR(50)  NOT NULL,
    content          VARCHAR(2000) NOT NULL,
    created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_replies_post_created (post_id, created_at),
    KEY idx_replies_user (user_id),
    CONSTRAINT fk_replies_post FOREIGN KEY (post_id) REFERENCES peer_posts (id) ON DELETE CASCADE,
    CONSTRAINT fk_replies_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------- wellness_resources
CREATE TABLE IF NOT EXISTS wellness_resources (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    title        VARCHAR(150) NOT NULL,
    category     VARCHAR(30)  NOT NULL,
    description  VARCHAR(500) NOT NULL,
    content      TEXT         NOT NULL,
    created_by   BIGINT       NULL,                   -- admin who created it (NULL for seed data / deleted admin)
    created_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_resources_category (category),
    CONSTRAINT fk_resources_creator FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_resources_category CHECK (category IN ('STRESS_MANAGEMENT','ACADEMIC_PRESSURE','SLEEP_HABITS',
        'EMOTIONAL_WELLBEING','TIME_MANAGEMENT','SELF_CARE','PROFESSIONAL_SUPPORT'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------- content_reports
CREATE TABLE IF NOT EXISTS content_reports (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    reporter_user_id  BIGINT       NOT NULL,
    reported_post_id  BIGINT       NOT NULL,
    reason            VARCHAR(500) NOT NULL,
    status            VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_report_once (reporter_user_id, reported_post_id),   -- one report per user per post
    KEY idx_reports_status (status, created_at),
    CONSTRAINT fk_reports_user FOREIGN KEY (reporter_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_reports_post FOREIGN KEY (reported_post_id) REFERENCES peer_posts (id) ON DELETE CASCADE,
    CONSTRAINT chk_reports_status CHECK (status IN ('OPEN', 'DISMISSED', 'ACTION_TAKEN'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------- reflection_sessions
CREATE TABLE IF NOT EXISTS reflection_sessions (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    user_id             BIGINT       NOT NULL,
    prompt              VARCHAR(500) NOT NULL,
    user_response       VARCHAR(5000) NOT NULL,
    assistant_response  VARCHAR(5000) NOT NULL,
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_reflection_user_created (user_id, created_at),
    CONSTRAINT fk_reflection_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------- auth_sessions (added table)
-- One row per active login. Only the SHA-256 hash of the token is stored.
CREATE TABLE IF NOT EXISTS auth_sessions (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    token_hash  CHAR(64)    NOT NULL,
    user_id     BIGINT      NOT NULL,
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    expires_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_auth_token_hash (token_hash),
    KEY idx_auth_user (user_id),
    KEY idx_auth_expires (expires_at),
    CONSTRAINT fk_auth_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;
