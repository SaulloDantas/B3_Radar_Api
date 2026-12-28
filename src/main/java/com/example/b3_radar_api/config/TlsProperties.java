package com.example.b3_radar_api.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.tls")
public record TlsProperties(boolean hstsEnabled, Duration hstsMaxAge) {

    public TlsProperties {
        hstsMaxAge = hstsMaxAge != null && !hstsMaxAge.isZero() && !hstsMaxAge.isNegative()
                ? hstsMaxAge
                : Duration.ofDays(365);
    }
}
