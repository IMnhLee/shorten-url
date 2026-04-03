package com.shortenurl.repository;

import com.shortenurl.model.ClickEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ClickEventRepository extends JpaRepository<ClickEvent, Long> {

    long countByUrlId(Long urlId);

    @Query("SELECT ce.referrer, COUNT(ce) FROM ClickEvent ce WHERE ce.url.id = :urlId AND ce.referrer IS NOT NULL GROUP BY ce.referrer ORDER BY COUNT(ce) DESC")
    List<Object[]> findTopReferrersByUrlId(Long urlId);

    @Query("SELECT ce.userAgent, COUNT(ce) FROM ClickEvent ce WHERE ce.url.id = :urlId AND ce.userAgent IS NOT NULL GROUP BY ce.userAgent ORDER BY COUNT(ce) DESC")
    List<Object[]> findTopUserAgentsByUrlId(Long urlId);
}
