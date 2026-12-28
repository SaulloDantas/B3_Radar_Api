package com.example.b3_radar_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Schema(description = "Histórico de dividendos e JCP de um ativo")
public record DividendoResponse(
        @Schema(description = "Código do ativo (ticker)", example = "PETR4") String ticker,
        @Schema(description = "Lista de proventos pagos ou anunciados") List<ProventoResponse> proventos) {

    @Schema(description = "Detalhe de um provento em dinheiro")
    public record ProventoResponse(
            @Schema(description = "Tipo do provento (ex.: DIVIDENDO, JCP)", example = "JCP") String tipo,
            @Schema(description = "Valor por ação", example = "0.425") BigDecimal valor,
            @Schema(description = "Data de pagamento (UTC)") Instant dataPagamento,
            @Schema(description = "Última data com direito ao provento (data-com, UTC)") Instant dataCom,
            @Schema(description = "Data de aprovação (UTC)") Instant dataAprovacao,
            @Schema(description = "Período de referência", example = "2T2026") String referenteA,
            @Schema(description = "Código ISIN do ativo", example = "BRPETRACNPR6") String codigoIsin) {
    }
}
