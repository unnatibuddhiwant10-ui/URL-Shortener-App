package com.urlshortener.repository;

import com.urlshortener.entity.ShortUrl;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ShortUrlRepository extends JpaRepository<ShortUrl, Long> {

    Optional<ShortUrl> findByShortCode(String shortCode);

    boolean existsByShortCode(String shortCode);

    List<ShortUrl> findAllByOrderByCreatedAtDesc();

    List<ShortUrl> findByOriginalUrlContainingIgnoreCaseOrShortCodeContainingIgnoreCaseOrderByCreatedAtDesc(
            String originalUrlQuery,
            String shortCodeQuery
    );

    @Modifying
    @Query("UPDATE ShortUrl s SET s.clickCount = s.clickCount + 1, s.lastAccessedAt = :accessedAt WHERE s.id = :id")
    void incrementClickCount(@Param("id") Long id, @Param("accessedAt") LocalDateTime accessedAt);

    @Query("SELECT COALESCE(SUM(s.clickCount), 0) FROM ShortUrl s")
    long sumTotalClicks();
}
