package com.shortenurl.dto;

import java.util.List;
import java.util.Map;

public record UrlStatsResponse(
        String shortCode,
        String originalUrl,
        long totalClicks,
        List<Map<String, Object>> topReferrers,
        List<Map<String, Object>> topUserAgents
) {
}
