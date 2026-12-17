package com.urlshortener.dto;

import java.time.LocalDateTime;
import java.util.List;

public record UrlStatsResponse(
        String shortCode,
        String shortUrl,
        String originalUrl,
        long totalClicks,
        LocalDateTime createdAt,
        LocalDateTime expiresAt,
        LocalDateTime lastAccessedAt,
        boolean expired,
        List<ClickEventDto> recentClicks
) {
}
