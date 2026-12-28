package com.example.b3_radar_api.config;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.convert.DurationUnit;

@ConfigurationProperties(prefix = "app.tls")
public record TlsProperties(
        boolean hstsEnabled,
        @DurationUnit(ChronoUnit.SECONDS) Duration hstsMaxAge) {

    public TlsProperties {
        hstsMaxAge = hstsMaxAge != null && !hstsMaxAge.isZero() && !hstsMaxAge.isNegative()
                ? hstsMaxAge
                : Duration.ofDays(365);
    }
}
