package com.shortenurl.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Duration defaultTtl,
        String cleanupCron,
        String baseUrl
) {
}
