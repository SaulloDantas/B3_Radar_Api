package com.example.b3_radar_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Resumo de um ativo listado na B3")
public record AtivoResumoResponse(
        @Schema(description = "Código do ativo (ticker)", example = "PETR4") String ticker,
        @Schema(description = "Nome do ativo", example = "PETROBRAS PN") String nome,
        @Schema(description = "Último preço de fechamento", example = "38.50") BigDecimal preco,
        @Schema(description = "Variação percentual", example = "1.25") BigDecimal variacaoPercentual,
        @Schema(description = "Volume negociado", example = "34024700") Long volume,
        @Schema(description = "Valor de mercado", example = "502000000000") BigDecimal valorMercado,
        @Schema(description = "Setor de atuação", example = "Energy Minerals") String setor,
        @Schema(description = "Subsetor de atuação") String subsetor,
        @Schema(description = "Tipo do ativo (stock, fund, bdr)", example = "stock") String tipo,
        @Schema(description = "Subtipo do ativo (stock, fii, etf, bdr...)", example = "stock") String subtipo,
        @Schema(description = "URL do logotipo") String logoUrl) {
}
