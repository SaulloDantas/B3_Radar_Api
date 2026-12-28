package com.example.b3_radar_api.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.cache")
public record CacheProperties(
        Duration cotacoesTtl,
        Duration historicoTtl,
        Duration dividendosTtl,
        Duration ativosTtl,
        Duration setoresTtl,
        Duration tickersTtl,
        long maxSize) {

    public CacheProperties {
        cotacoesTtl = cotacoesTtl != null ? cotacoesTtl : Duration.ofMinutes(2);
        historicoTtl = historicoTtl != null ? historicoTtl : Duration.ofMinutes(30);
        dividendosTtl = dividendosTtl != null ? dividendosTtl : Duration.ofHours(6);
        ativosTtl = ativosTtl != null ? ativosTtl : Duration.ofMinutes(15);
        setoresTtl = setoresTtl != null ? setoresTtl : Duration.ofHours(12);
        tickersTtl = tickersTtl != null ? tickersTtl : Duration.ofMinutes(2);
        maxSize = maxSize > 0 ? maxSize : 500;
    }
}
