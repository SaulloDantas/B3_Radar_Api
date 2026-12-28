package com.example.b3_radar_api.client;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BrapiAssetListResponse(
        List<StockItem> stocks,
        List<String> availableSectors,
        Integer currentPage,
        Integer totalPages,
        Integer itemsPerPage,
        Integer totalCount,
        Boolean hasNextPage) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StockItem(
            String stock,
            String name,
            BigDecimal close,
            BigDecimal change,
            Long volume,
            @JsonProperty("market_cap") @JsonAlias("market_cap_basic") BigDecimal marketCapBasic,
            String logo,
            String sector,
            String subsector,
            String type,
            String subType) {
    }
}
