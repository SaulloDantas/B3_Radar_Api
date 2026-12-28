package com.example.b3_radar_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Resumo de um ativo listado na B3")
public record AtivoResumoResponse(
        @Schema(description = "Código do ativo (ticker)", example = "PETR4") String ticker,
        @Schema(description = "Nome do ativo", example = "PETROLEO BRASILEIRO S.A. PETROBRAS") String nome,
        @Schema(description = "Último preço de fechamento", example = "38.50") BigDecimal preco,
        @Schema(description = "Variação percentual", example = "1.25") BigDecimal variacaoPercentual,
        @Schema(description = "Volume negociado", example = "34024700") Long volume,
        @Schema(description = "Valor de mercado", example = "502000000000") BigDecimal valorMercado,
        @Schema(description = "Setor de atuação", example = "Energy Minerals") String setor,
        @Schema(description = "Subsetor de atuação") String subsetor,
        @Schema(description = "Tipo do ativo (stock, fund, bdr)", example = "stock") String tipo,
        @Schema(description = "Subtipo do ativo (stock, unit, fii, etf, bdr...)", example = "stock") String subtipo,
        @Schema(description = "URL do logotipo") String logoUrl,
        @Schema(description = "Código ISIN do ativo", example = "BRPETRACNPR6") String isin,
        @Schema(description = "Nome completo do ativo", example = "Petroleo Brasileiro SA Petrobras Preference Shares") String nomeLongo,
        @Schema(description = "Moeda da cotação", example = "BRL") String moeda,
        @Schema(description = "Bolsa de negociação", example = "B3") String bolsa,
        @Schema(description = "Indica se o ativo está em negociação", example = "true") Boolean ativoAtivo,
        @Schema(description = "Quantidade de ações, ADRs ou cotas representadas por um BDR", example = "0.05") BigDecimal proporcaoBdr,
        @Schema(description = "O que o BDR representa: stock, reit ou etf", example = "stock") String tipoBdr,
        @Schema(description = "Classificação setorial oficial da B3, em português") ClassificacaoB3 classificacaoB3) {

    @Schema(description = "Classificação setorial da B3 em português")
    public record ClassificacaoB3(
            @Schema(description = "Setor econômico", example = "Petróleo, Gás e Biocombustíveis") String setor,
            @Schema(description = "Subsetor") String subsetor,
            @Schema(description = "Segmento", example = "Exploração, Refino e Distribuição") String segmento) {
    }
}
