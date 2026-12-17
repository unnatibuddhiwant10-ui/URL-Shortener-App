package com.urlshortener.dto;

import java.time.LocalDateTime;

public record ShortUrlResponse(
        Long id,
        String shortCode,
        String shortUrl,
        String originalUrl,
        long clickCount,
        LocalDateTime createdAt,
        LocalDateTime expiresAt,
        LocalDateTime lastAccessedAt,
        boolean expired
) {
}
