package com.example.b3_radar_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "Status de disponibilidade da API")
public record StatusResponse(
        @Schema(description = "Estado da aplicação", example = "UP") String status,
        @Schema(description = "Nome da aplicação", example = "b3-radar-api") String aplicacao,
        @Schema(description = "Data/hora da verificação (UTC)") Instant timestamp) {
}
