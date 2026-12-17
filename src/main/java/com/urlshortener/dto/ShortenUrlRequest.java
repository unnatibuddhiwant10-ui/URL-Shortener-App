package com.urlshortener.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ShortenUrlRequest {

    @NotBlank(message = "Original URL is required.")
    @Size(max = 2048, message = "URL length must not exceed 2048 characters.")
    private String originalUrl;

    @Pattern(
            regexp = "^$|^[a-zA-Z0-9_-]{3,32}$",
            message = "Custom alias must be 3-32 characters using only letters, numbers, '-' or '_'."
    )
    private String customAlias;

    @Min(value = 1, message = "Expiry days must be at least 1.")
    @Max(value = 3650, message = "Expiry days must not exceed 3650.")
    private Integer expiryDays;

    public String getOriginalUrl() {
        return originalUrl;
    }

    public void setOriginalUrl(String originalUrl) {
        this.originalUrl = originalUrl;
    }

    public String getCustomAlias() {
        return customAlias;
    }

    public void setCustomAlias(String customAlias) {
        this.customAlias = customAlias;
    }

    public Integer getExpiryDays() {
        return expiryDays;
    }

    public void setExpiryDays(Integer expiryDays) {
        this.expiryDays = expiryDays;
    }
}
