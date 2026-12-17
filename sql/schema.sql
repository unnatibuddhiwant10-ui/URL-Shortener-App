-- MySQL Schema for URL Shortener Application
CREATE DATABASE IF NOT EXISTS url_shortener
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE url_shortener;

CREATE TABLE IF NOT EXISTS short_urls (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    short_code VARCHAR(32) NOT NULL UNIQUE,
    original_url VARCHAR(2048) NOT NULL,
    click_count BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6) NULL,
    last_accessed_at DATETIME(6) NULL,
    INDEX idx_short_code (short_code),
    INDEX idx_created_at (created_at)
);

CREATE TABLE IF NOT EXISTS url_clicks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    short_url_id BIGINT NOT NULL,
    clicked_at DATETIME(6) NOT NULL,
    referrer VARCHAR(512) NULL,
    user_agent VARCHAR(512) NULL,
    INDEX idx_clicks_short_url_id (short_url_id),
    INDEX idx_clicks_clicked_at (clicked_at),
    CONSTRAINT fk_url_clicks_short_url
        FOREIGN KEY (short_url_id) REFERENCES short_urls(id)
        ON DELETE CASCADE
);
