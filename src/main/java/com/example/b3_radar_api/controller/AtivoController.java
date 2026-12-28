package com.example.b3_radar_api.controller;

import com.example.b3_radar_api.dto.FacetasResponse;
import com.example.b3_radar_api.dto.ListaAtivosResponse;
import com.example.b3_radar_api.service.AtivoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ativos")
@Tag(name = "Ativos", description = "Descoberta, busca, filtros e listagem de setores da B3")
public class AtivoController {

    private static final String ASSET_TYPE = "stock|fund|bdr";
    private static final String SUB_TYPE = "stock|unit|fii|etf|fi-infra|fi-agro|fip|fidc|bdr|warrant";
    private static final String BDR_TYPE = "stock|reit|etf";
    private static final String SORT_BY = "symbol|name|close|change|volume|marketCap";
    private static final String SORT_ORDER = "asc|desc";
    private static final String ISIN = "[A-Z]{2}[A-Z0-9]{9}[0-9]";

    private final AtivoService service;

    public AtivoController(AtivoService service) {
        this.service = service;
    }

    @Operation(
            summary = "Listar e buscar ativos da B3",
            description = "Permite filtrar ativos por texto (ticker, nome ou ticker antigo), tipo, subtipo, setor, "
                    + "subsetor, tipo de BDR e ISIN, com ordenação e paginação. Consulte /api/ativos/facetas para "
                    + "descobrir os valores disponíveis nos filtros.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista de ativos retornada"),
        @ApiResponse(responseCode = "400", description = "Filtros inválidos", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "429", description = "Limite de requisições excedido", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "502", description = "Falha na comunicação com a brapi", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping
    public ListaAtivosResponse listar(
            @Parameter(description = "Busca parcial por ticker, nome da empresa ou ticker antigo", example = "petr")
            @RequestParam(required = false) @Size(max = 50) String search,
            @Parameter(description = "Tipo do ativo: stock, fund ou bdr", example = "stock")
            @RequestParam(required = false) @Pattern(regexp = ASSET_TYPE) String type,
            @Parameter(description = "Subtipo do ativo: stock, unit, fii, etf, fi-infra, fi-agro, fip, fidc, bdr ou warrant", example = "fii")
            @RequestParam(required = false) @Pattern(regexp = SUB_TYPE) String subType,
            @Parameter(description = "Setor de atuação (consulte GET /api/ativos/facetas)", example = "Energy Minerals")
            @RequestParam(required = false) @Size(max = 80) String sector,
            @Parameter(description = "Subsetor de atuação (consulte GET /api/ativos/facetas)", example = "Petróleo, Gás e Biocombustíveis")
            @RequestParam(required = false) @Size(max = 120) String subsector,
            @Parameter(description = "Tipo do BDR: stock, reit ou etf. Retorna apenas BDRs", example = "reit")
            @RequestParam(required = false) @Pattern(regexp = BDR_TYPE) String bdrType,
            @Parameter(description = "Código ISIN completo (também retorna o ticker fracionário)", example = "BRPETRACNPR6")
            @RequestParam(required = false) @Pattern(regexp = ISIN) String isin,
            @Parameter(description = "Campo de ordenação", example = "volume")
            @RequestParam(defaultValue = "volume") @Pattern(regexp = SORT_BY) String sortBy,
            @Parameter(description = "Ordem de ordenação", example = "desc")
            @RequestParam(defaultValue = "desc") @Pattern(regexp = SORT_ORDER) String sortOrder,
            @Parameter(description = "Quantidade de itens por página (1 a 100)", example = "20")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) Integer limit,
            @Parameter(description = "Número da página (a partir de 1)", example = "1")
            @RequestParam(defaultValue = "1") @Min(1) Integer page) {
        return service.listar(
                search, type, subType, sector, subsector, bdrType, isin, sortBy, sortOrder, limit, page);
    }

    @Operation(summary = "Listar setores disponíveis", description = "Retorna os setores disponíveis na B3 para uso no filtro 'sector' de GET /api/ativos.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista de setores retornada"),
        @ApiResponse(responseCode = "429", description = "Limite de requisições excedido", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "502", description = "Falha na comunicação com a brapi", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/setores")
    public List<String> listarSetores() {
        return service.listarSetores();
    }

    @Operation(summary = "Listar valores disponíveis nos filtros", description = "Retorna setores, subsetores, tipos e subtipos aceitos pelos filtros de GET /api/ativos.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Facetas retornadas"),
        @ApiResponse(responseCode = "429", description = "Limite de requisições excedido", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "502", description = "Falha na comunicação com a brapi", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/facetas")
    public FacetasResponse listarFacetas() {
        return service.listarFacetas();
    }
}
