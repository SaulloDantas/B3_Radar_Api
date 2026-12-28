package com.example.b3_radar_api.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(
        boolean enabled,
        int maxRequests,
        Duration window,
        boolean trustProxyHeaders) {

    public RateLimitProperties {
        maxRequests = maxRequests > 0 ? maxRequests : 60;
        window = window != null && !window.isZero() && !window.isNegative() ? window : Duration.ofMinutes(1);
    }
}
