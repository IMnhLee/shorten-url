package com.shortenurl.controller;

import com.shortenurl.dto.CreateUrlRequest;
import com.shortenurl.dto.UrlResponse;
import com.shortenurl.dto.UrlStatsResponse;
import com.shortenurl.service.AnalyticsService;
import com.shortenurl.service.UrlService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/urls")
public class UrlController {

    private final UrlService urlService;
    private final AnalyticsService analyticsService;

    public UrlController(UrlService urlService, AnalyticsService analyticsService) {
        this.urlService = urlService;
        this.analyticsService = analyticsService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UrlResponse createUrl(@Valid @RequestBody CreateUrlRequest request) {
        return urlService.createUrl(request.url());
    }

    @GetMapping("/{shortCode}")
    public UrlResponse getUrl(@PathVariable String shortCode) {
        return urlService.getUrl(shortCode);
    }

    @DeleteMapping("/{shortCode}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUrl(@PathVariable String shortCode) {
        urlService.deleteUrl(shortCode);
    }

    @GetMapping
    public Page<UrlResponse> listUrls(Pageable pageable) {
        return urlService.listUrls(pageable);
    }

    @GetMapping("/{shortCode}/stats")
    public UrlStatsResponse getStats(@PathVariable String shortCode) {
        return analyticsService.getStats(shortCode);
    }
}
