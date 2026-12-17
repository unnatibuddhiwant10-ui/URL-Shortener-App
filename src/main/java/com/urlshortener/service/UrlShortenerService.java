package com.urlshortener.service;

import com.urlshortener.dto.ClickEventDto;
import com.urlshortener.dto.ShortUrlResponse;
import com.urlshortener.dto.ShortenUrlRequest;
import com.urlshortener.dto.UrlStatsResponse;
import com.urlshortener.entity.ShortUrl;
import com.urlshortener.entity.UrlClick;
import com.urlshortener.exception.DuplicateAliasException;
import com.urlshortener.exception.InvalidUrlException;
import com.urlshortener.exception.UrlExpiredException;
import com.urlshortener.exception.UrlNotFoundException;
import com.urlshortener.repository.ShortUrlRepository;
import com.urlshortener.repository.UrlClickRepository;
import com.urlshortener.util.ShortCodeGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class UrlShortenerService {

    private static final Set<String> RESERVED_PATHS = Set.of(
            "api", "swagger-ui", "swagger-ui.html", "api-docs",
            "actuator", "index.html", "favicon.ico", "error", "health"
    );

    private final ShortUrlRepository shortUrlRepository;
    private final UrlClickRepository urlClickRepository;
    private final ShortCodeGenerator shortCodeGenerator;

    public UrlShortenerService(
            ShortUrlRepository shortUrlRepository,
            UrlClickRepository urlClickRepository,
            ShortCodeGenerator shortCodeGenerator
    ) {
        this.shortUrlRepository = shortUrlRepository;
        this.urlClickRepository = urlClickRepository;
        this.shortCodeGenerator = shortCodeGenerator;
    }

    @Transactional
    public ShortUrlResponse createShortUrl(ShortenUrlRequest request, String baseUrl) {
        String normalizedUrl = validateAndNormalizeUrl(request.getOriginalUrl());
        String shortCode = resolveShortCode(request.getCustomAlias());

        ShortUrl entity = new ShortUrl();
        entity.setOriginalUrl(normalizedUrl);
        entity.setShortCode(shortCode);
        entity.setClickCount(0L);
        if (request.getExpiryDays() != null) {
            entity.setExpiresAt(LocalDateTime.now().plusDays(request.getExpiryDays()));
        }

        ShortUrl saved = shortUrlRepository.save(entity);
        return toResponse(saved, baseUrl);
    }

    @Transactional
    public String resolveAndTrackClick(String shortCode, String referrer, String userAgent) {
        ShortUrl shortUrl = shortUrlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException(shortCode));

        if (shortUrl.isExpired()) {
            throw new UrlExpiredException(shortCode);
        }

        LocalDateTime now = LocalDateTime.now();
        shortUrlRepository.incrementClickCount(shortUrl.getId(), now);

        UrlClick click = new UrlClick();
        click.setShortUrl(shortUrl);
        click.setClickedAt(now);
        click.setReferrer(truncate(referrer, 512));
        click.setUserAgent(truncate(userAgent, 512));
        urlClickRepository.save(click);

        return shortUrl.getOriginalUrl();
    }

    @Transactional(readOnly = true)
    public UrlStatsResponse getStats(String shortCode, String baseUrl) {
        ShortUrl shortUrl = shortUrlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException(shortCode));

        List<ClickEventDto> recentClicks = urlClickRepository
                .findTop20ByShortUrlIdOrderByClickedAtDesc(shortUrl.getId())
                .stream()
                .map(c -> new ClickEventDto(c.getClickedAt(), c.getReferrer(), c.getUserAgent()))
                .toList();

        return new UrlStatsResponse(
                shortUrl.getShortCode(),
                buildShortLink(baseUrl, shortUrl.getShortCode()),
                shortUrl.getOriginalUrl(),
                shortUrl.getClickCount(),
                shortUrl.getCreatedAt(),
                shortUrl.getExpiresAt(),
                shortUrl.getLastAccessedAt(),
                shortUrl.isExpired(),
                recentClicks
        );
    }

    @Transactional(readOnly = true)
    public List<ShortUrlResponse> listUrls(String search, String baseUrl) {
        List<ShortUrl> urls = (search == null || search.isBlank())
                ? shortUrlRepository.findAllByOrderByCreatedAtDesc()
                : shortUrlRepository.findByOriginalUrlContainingIgnoreCaseOrShortCodeContainingIgnoreCaseOrderByCreatedAtDesc(
                        search.trim(), search.trim()
                );

        return urls.stream()
                .map(u -> toResponse(u, baseUrl))
                .toList();
    }

    @Transactional
    public void deleteShortUrl(String shortCode) {
        ShortUrl shortUrl = shortUrlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException(shortCode));
        shortUrlRepository.delete(shortUrl);
    }

    @Transactional(readOnly = true)
    public long getTotalUrlsCount() {
        return shortUrlRepository.count();
    }

    @Transactional(readOnly = true)
    public long getTotalClicksCount() {
        return shortUrlRepository.sumTotalClicks();
    }

    private String resolveShortCode(String customAlias) {
        if (customAlias != null && !customAlias.isBlank()) {
            String alias = customAlias.trim();
            if (RESERVED_PATHS.contains(alias.toLowerCase())) {
                throw new InvalidUrlException("The alias '" + alias + "' is reserved and cannot be used.");
            }
            if (shortUrlRepository.existsByShortCode(alias)) {
                throw new DuplicateAliasException(alias);
            }
            return alias;
        }

        for (int attempt = 0; attempt < 10; attempt++) {
            String candidate = shortCodeGenerator.generate();
            if (!RESERVED_PATHS.contains(candidate.toLowerCase())
                    && !shortUrlRepository.existsByShortCode(candidate)) {
                return candidate;
            }
        }
        return shortCodeGenerator.generate(9);
    }

    private static String validateAndNormalizeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new InvalidUrlException("Original URL cannot be blank.");
        }
        String trimmed = rawUrl.trim();
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            trimmed = "https://" + trimmed;
        }
        try {
            URI uri = new URI(trimmed);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                throw new InvalidUrlException("Only HTTP and HTTPS URLs are supported.");
            }
            if (host == null || host.isBlank() || !host.contains(".")) {
                if (!"localhost".equalsIgnoreCase(host)) {
                    throw new InvalidUrlException("Please enter a valid domain URL (e.g., https://example.com).");
                }
            }
            return trimmed;
        } catch (URISyntaxException ex) {
            throw new InvalidUrlException("Invalid URL syntax: " + ex.getMessage());
        }
    }

    private static ShortUrlResponse toResponse(ShortUrl entity, String baseUrl) {
        return new ShortUrlResponse(
                entity.getId(),
                entity.getShortCode(),
                buildShortLink(baseUrl, entity.getShortCode()),
                entity.getOriginalUrl(),
                entity.getClickCount(),
                entity.getCreatedAt(),
                entity.getExpiresAt(),
                entity.getLastAccessedAt(),
                entity.isExpired()
        );
    }

    private static String buildShortLink(String baseUrl, String shortCode) {
        String cleanBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        return cleanBase + "/" + shortCode;
    }

    private static String truncate(String value, int maxLen) {
        if (value == null) return null;
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
