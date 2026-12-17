package com.urlshortener.controller;

import com.urlshortener.dto.ShortUrlResponse;
import com.urlshortener.dto.ShortenUrlRequest;
import com.urlshortener.dto.UrlStatsResponse;
import com.urlshortener.service.UrlShortenerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "*")
@Tag(name = "URL Shortener API", description = "Endpoints for shortening URLs, inspecting click stats, and managing links")
public class UrlShortenerController {

    private final UrlShortenerService urlShortenerService;
    private final String configuredBaseUrl;

    public UrlShortenerController(
            UrlShortenerService urlShortenerService,
            @Value("${app.base-url:}") String configuredBaseUrl
    ) {
        this.urlShortenerService = urlShortenerService;
        this.configuredBaseUrl = configuredBaseUrl;
    }

    @PostMapping("/urls")
    @Operation(summary = "Shorten a long URL", description = "Generates a Base62 short code (or uses a custom alias) and stores the mapping in MySQL.")
    public ResponseEntity<ShortUrlResponse> shortenUrl(
            @Valid @RequestBody ShortenUrlRequest request,
            HttpServletRequest httpRequest
    ) {
        String baseUrl = resolveBaseUrl(httpRequest);
        ShortUrlResponse response = urlShortenerService.createShortUrl(request, baseUrl);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/urls")
    @Operation(summary = "List shortened URLs", description = "Returns all shortened URLs ordered by creation date, with optional search filtering.")
    public List<ShortUrlResponse> listUrls(
            @RequestParam(required = false) String search,
            HttpServletRequest httpRequest
    ) {
        return urlShortenerService.listUrls(search, resolveBaseUrl(httpRequest));
    }

    @GetMapping("/urls/{shortCode}/stats")
    @Operation(summary = "Get click statistics", description = "Returns total click count, timestamps, and recent click events for a short link.")
    public UrlStatsResponse getUrlStats(
            @PathVariable String shortCode,
            HttpServletRequest httpRequest
    ) {
        return urlShortenerService.getStats(shortCode, resolveBaseUrl(httpRequest));
    }

    @DeleteMapping("/urls/{shortCode}")
    @Operation(summary = "Delete a short link")
    public ResponseEntity<Void> deleteUrl(@PathVariable String shortCode) {
        urlShortenerService.deleteShortUrl(shortCode);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/health")
    @Operation(summary = "API Health and Summary")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "URL Shortener API",
                "totalUrls", urlShortenerService.getTotalUrlsCount(),
                "totalClicks", urlShortenerService.getTotalClicksCount()
        );
    }

    private String resolveBaseUrl(HttpServletRequest request) {
        if (configuredBaseUrl != null && !configuredBaseUrl.isBlank()) {
            return configuredBaseUrl.trim();
        }
        return ServletUriComponentsBuilder.fromRequestUri(request)
                .replacePath(request.getContextPath())
                .replaceQuery(null)
                .build()
                .toUriString();
    }
}
