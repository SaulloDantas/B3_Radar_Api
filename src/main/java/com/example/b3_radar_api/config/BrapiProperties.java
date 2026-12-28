package com.example.b3_radar_api.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "brapi")
public record BrapiProperties(String baseUrl, String token, Duration connectTimeout, Duration readTimeout) {
}
