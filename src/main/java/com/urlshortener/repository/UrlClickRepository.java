package com.urlshortener.repository;

import com.urlshortener.entity.UrlClick;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UrlClickRepository extends JpaRepository<UrlClick, Long> {

    List<UrlClick> findTop20ByShortUrlIdOrderByClickedAtDesc(Long shortUrlId);
}
