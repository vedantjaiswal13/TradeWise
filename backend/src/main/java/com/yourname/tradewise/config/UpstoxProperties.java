// Configuration properties for Upstox API integration; bound from application.yml and read by Upstox services.
package com.yourname.tradewise.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "tradewise.upstox")
public record UpstoxProperties(
        String analyticsToken,
        String baseUrl,
        String instrumentsUrl,
        int ltpCacheTtlSeconds,
        int intradayCacheTtlSeconds,
        int dailyCacheTtlSeconds,
        int maxFeedSubscriptions,
        int rateLimitPerSecond
) {
}
