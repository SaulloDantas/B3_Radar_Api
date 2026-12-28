package com.example.b3_radar_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;

@Schema(description = "Dados de cotação de um ativo da B3")
public record CotacaoResponse(
        @Schema(description = "Código do ativo (ticker)", example = "PETR4") String ticker,
        @Schema(description = "Moeda da cotação", example = "BRL") String moeda,
        @Schema(description = "Preço atual ou último fechamento", example = "38.50") BigDecimal preco,
        @Schema(description = "Variação percentual no pregão", example = "1.25") BigDecimal variacaoPercentual,
        @Schema(description = "Data e hora da cotação (UTC)") Instant dataHora,
        @Schema(description = "Nome resumido do ativo", example = "PETROBRAS PN") String nome,
        @Schema(description = "Variação absoluta no pregão", example = "0.48") BigDecimal variacao,
        @Schema(description = "Preço de abertura", example = "38.10") BigDecimal abertura,
        @Schema(description = "Preço máximo do dia", example = "38.90") BigDecimal maximaDia,
        @Schema(description = "Preço mínimo do dia", example = "37.95") BigDecimal minimaDia,
        @Schema(description = "Fechamento anterior", example = "38.02") BigDecimal fechamentoAnterior,
        @Schema(description = "Volume negociado no dia", example = "34024700") Long volume,
        @Schema(description = "Valor de mercado da empresa", example = "502000000000") BigDecimal valorMercado,
        @Schema(description = "URL do logotipo do ativo") String logoUrl) {
}
