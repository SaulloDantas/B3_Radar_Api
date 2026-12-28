package com.example.b3_radar_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Resposta paginada com ativos da B3")
public record ListaAtivosResponse(
        @Schema(description = "Ativos encontrados") List<AtivoResumoResponse> ativos,
        @Schema(description = "Página atual", example = "1") Integer paginaAtual,
        @Schema(description = "Total de páginas", example = "5") Integer totalPaginas,
        @Schema(description = "Quantidade de itens por página", example = "20") Integer itensPorPagina,
        @Schema(description = "Total de ativos encontrados", example = "95") Integer totalItens,
        @Schema(description = "Indica se existe próxima página", example = "true") Boolean temProximaPagina) {
}
