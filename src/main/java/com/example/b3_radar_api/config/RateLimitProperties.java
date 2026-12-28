package com.example.b3_radar_api.config;

import java.time.Duration;
import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(
        boolean enabled,
        int maxRequests,
        Duration window,
        boolean trustProxyHeaders,
        String backend,
        String redisKeyPrefix,
        boolean redisFailOpen) {

    public RateLimitProperties {
        maxRequests = maxRequests > 0 ? maxRequests : 60;
        window = window != null && !window.isZero() && !window.isNegative() ? window : Duration.ofMinutes(1);
        String normalizedBackend = StringUtils.hasText(backend) ? backend.trim().toLowerCase(Locale.ROOT) : "local";
        backend = "redis".equals(normalizedBackend) ? "redis" : "local";
        redisKeyPrefix = StringUtils.hasText(redisKeyPrefix) ? redisKeyPrefix.trim() : "b3-radar:rate-limit:";
    }

    public boolean isRedis() {
        return "redis".equals(backend);
    }
}
