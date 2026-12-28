package com.example.b3_radar_api.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BrapiHistoricalResponse(List<Result> results) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Result(String symbol, String currency, Data data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Data(List<PricePoint> historicalDataPrice) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PricePoint(
            Long date,
            BigDecimal open,
            BigDecimal high,
            BigDecimal low,
            BigDecimal close,
            BigDecimal adjustedClose,
            Long volume) {
    }
}
