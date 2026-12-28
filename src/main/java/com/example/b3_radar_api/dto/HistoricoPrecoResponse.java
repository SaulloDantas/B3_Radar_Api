package com.example.b3_radar_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Schema(description = "Série histórica de preços (OHLCV) de um ativo")
public record HistoricoPrecoResponse(
        @Schema(description = "Código do ativo (ticker)", example = "PETR4") String ticker,
        @Schema(description = "Moeda dos preços", example = "BRL") String moeda,
        @Schema(description = "Janela consultada", example = "1mo") String range,
        @Schema(description = "Intervalo entre registros", example = "1d") String interval,
        @Schema(description = "Pontos históricos ordenados conforme retorno da brapi") List<PontoHistorico> precos) {

    @Schema(description = "Registro de preço OHLCV em um período")
    public record PontoHistorico(
            @Schema(description = "Data/hora do pregão (UTC)") Instant dataHora,
            @Schema(description = "Preço de abertura") BigDecimal abertura,
            @Schema(description = "Preço máximo") BigDecimal maxima,
            @Schema(description = "Preço mínimo") BigDecimal minima,
            @Schema(description = "Preço de fechamento") BigDecimal fechamento,
            @Schema(description = "Preço de fechamento ajustado por proventos e eventos") BigDecimal fechamentoAjustado,
            @Schema(description = "Volume negociado") Long volume) {
    }
}
