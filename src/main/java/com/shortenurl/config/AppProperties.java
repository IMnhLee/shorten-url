package com.shortenurl.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@ConfigurationProperties(prefix = "app")
@Validated
public record AppProperties(
        @NotNull Duration defaultTtl,
        @NotBlank String cleanupCron,
        @NotBlank String baseUrl
) {
}
