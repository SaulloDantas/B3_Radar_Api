package com.example.b3_radar_api.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BrapiDividendsResponse(List<Result> results) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Result(String symbol, Data data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Data(List<CashDividend> cashDividends) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CashDividend(
            String assetIssued,
            Instant paymentDate,
            BigDecimal rate,
            String relatedTo,
            Instant approvedOn,
            String isinCode,
            String label,
            Instant lastDatePrior) {
    }
}
