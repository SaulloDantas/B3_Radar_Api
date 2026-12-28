package com.example.b3_radar_api.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BrapiTickerListResponse(
        List<TickerItem> results,
        Pagination pagination) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TickerItem(
            String symbol,
            String name,
            String longName,
            String assetType,
            String subType,
            String currency,
            String sector,
            String subsector,
            String logoUrl,
            QuoteSummary quote) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record QuoteSummary(
            BigDecimal lastPrice,
            BigDecimal changePercent,
            Long volume,
            BigDecimal marketCap) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Pagination(
            Integer page,
            Integer limit,
            Integer totalItems,
            Integer totalPages,
            Boolean hasNextPage) {
    }
}
