package com.example.b3_radar_api.client;

public record BrapiTickerFiltros(
        String search,
        String type,
        String subType,
        String sector,
        String subsector,
        String bdrType,
        String isin,
        String sortBy,
        String sortOrder,
        Integer page,
        Integer limit) {

    public static BrapiTickerFiltros pagina(Integer page, Integer limit) {
        return new BrapiTickerFiltros(null, null, null, null, null, null, null, null, null, page, limit);
    }
}
