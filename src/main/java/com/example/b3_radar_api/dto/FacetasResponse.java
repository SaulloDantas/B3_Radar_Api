package com.example.b3_radar_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Valores disponíveis para os filtros de ativos da B3")
public record FacetasResponse(
        @Schema(description = "Setores aceitos no filtro sector") List<String> setores,
        @Schema(description = "Subsetores aceitos no filtro subsector") List<String> subsetores,
        @Schema(description = "Tipos aceitos no filtro type (stock, fund, bdr)") List<String> tipos,
        @Schema(description = "Subtipos aceitos no filtro subType") List<String> subtipos) {
}
