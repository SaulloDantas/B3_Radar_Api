package com.example.b3_radar_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Ticker da B3 com resumo da cotação atual")
public record TickerCotacaoResponse(
        @Schema(description = "Código do ativo (ticker)", example = "PETR4") String ticker,
        @Schema(description = "Nome da empresa ou do fundo", example = "PETROBRAS PN") String nome,
        @Schema(description = "Último preço negociado", example = "38.50") BigDecimal preco,
        @Schema(description = "Variação percentual no pregão", example = "1.25") BigDecimal variacaoPercentual,
        @Schema(description = "Volume negociado no dia", example = "34024700") Long volume,
        @Schema(description = "Valor de mercado em reais", example = "502000000000") BigDecimal valorMercado,
        @Schema(description = "Moeda da cotação", example = "BRL") String moeda,
        @Schema(description = "Tipo do ativo (stock, fund, bdr)", example = "stock") String tipo,
        @Schema(description = "Subtipo do ativo (stock, unit, fii, etf, bdr...)", example = "stock") String subtipo,
        @Schema(description = "Setor de atuação", example = "Energy Minerals") String setor,
        @Schema(description = "Subsetor de atuação") String subsetor,
        @Schema(description = "URL do logotipo") String logoUrl) {
}
