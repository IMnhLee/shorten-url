package com.shortenurl.repository;

import com.shortenurl.model.Url;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface UrlRepository extends JpaRepository<Url, UUID> {

    Optional<Url> findByShortCode(String shortCode);

    Optional<Url> findByOriginalUrl(String originalUrl);

    Page<Url> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Transactional
    @Modifying
    @Query("DELETE FROM Url u WHERE u.expiresAt < :now")
    int deleteExpiredBefore(Instant now);
}
