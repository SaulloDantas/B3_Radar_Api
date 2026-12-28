package com.example.b3_radar_api.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BrapiTickerListResponse(
        List<TickerItem> results,
        Pagination pagination,
        Facets facets) {

    public BrapiTickerListResponse(List<TickerItem> results, Pagination pagination) {
        this(results, pagination, null);
    }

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
            QuoteSummary quote,
            String isin,
            String exchange,
            @JsonProperty("isActive") Boolean isActive,
            BigDecimal bdrRatio,
            String bdrType,
            Classification b3Classification,
            Classification bdrClassification) {

        public TickerItem(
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
            this(symbol, name, longName, assetType, subType, currency, sector, subsector, logoUrl, quote,
                    null, null, null, null, null, null, null);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record QuoteSummary(
            BigDecimal lastPrice,
            BigDecimal changePercent,
            Long volume,
            BigDecimal marketCap) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Classification(
            String sector,
            String subsector,
            String segment) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Facets(
            List<String> sectors,
            List<String> subsectors,
            List<String> assetTypes,
            List<String> subTypes) {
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
