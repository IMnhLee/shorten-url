package com.shortenurl.service;

import com.shortenurl.dto.UrlStatsResponse;
import com.shortenurl.model.ClickEvent;
import com.shortenurl.model.Url;
import com.shortenurl.repository.ClickEventRepository;
import com.shortenurl.repository.UrlRepository;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class AnalyticsService {

    private final UrlRepository urlRepository;
    private final ClickEventRepository clickEventRepository;

    public AnalyticsService(UrlRepository urlRepository, ClickEventRepository clickEventRepository) {
        this.urlRepository = urlRepository;
        this.clickEventRepository = clickEventRepository;
    }

    @Async
    public void recordClick(String shortCode, String referrer, String userAgent, String ipAddress) {
        urlRepository.findByShortCode(shortCode).ifPresent(url -> {
            ClickEvent event = new ClickEvent(url, Instant.now(), referrer, userAgent, ipAddress);
            clickEventRepository.save(event);
        });
    }

    public UrlStatsResponse getStats(String shortCode) {
        Url url = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Short URL not found"));

        long totalClicks = clickEventRepository.countByUrlId(url.getId());

        List<UrlStatsResponse.ReferrerStat> topReferrers = clickEventRepository.findTopReferrersByUrlId(url.getId())
                .stream()
                .map(row -> new UrlStatsResponse.ReferrerStat((String) row[0], (Long) row[1]))
                .toList();

        List<UrlStatsResponse.UserAgentStat> topUserAgents = clickEventRepository.findTopUserAgentsByUrlId(url.getId())
                .stream()
                .map(row -> new UrlStatsResponse.UserAgentStat((String) row[0], (Long) row[1]))
                .toList();

        return new UrlStatsResponse(url.getShortCode(), url.getOriginalUrl(), totalClicks, topReferrers, topUserAgents);
    }
}
