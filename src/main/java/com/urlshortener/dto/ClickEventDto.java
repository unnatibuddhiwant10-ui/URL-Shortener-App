package com.urlshortener.dto;

import java.time.LocalDateTime;

public record ClickEventDto(
        LocalDateTime clickedAt,
        String referrer,
        String userAgent
) {
}
