package com.shortenurl.dto;

import java.util.List;

public record UrlStatsResponse(
        String shortCode,
        String originalUrl,
        long totalClicks,
        List<ReferrerStat> topReferrers,
        List<UserAgentStat> topUserAgents
) {
    public record ReferrerStat(String referrer, long count) {}
    public record UserAgentStat(String userAgent, long count) {}
}
