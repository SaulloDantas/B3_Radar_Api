package com.example.b3_radar_api.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BrapiQuoteResponse(List<Result> results) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Result(String symbol, Data data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Data(
            String shortName,
            String longName,
            String currency,
            BigDecimal regularMarketPrice,
            BigDecimal regularMarketChange,
            BigDecimal regularMarketChangePercent,
            BigDecimal regularMarketOpen,
            BigDecimal regularMarketDayHigh,
            BigDecimal regularMarketDayLow,
            BigDecimal regularMarketPreviousClose,
            Long regularMarketVolume,
            BigDecimal marketCap,
            Instant regularMarketTime,
            String logourl) {
    }
}
