package com.example.b3_radar_api.controller;

import com.example.b3_radar_api.dto.TickerCotacaoResponse;
import com.example.b3_radar_api.service.TickerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickers")
@Tag(name = "Tickers", description = "Listagem completa de tickers da B3 com resumo da cotação")
public class TickerController {

    private final TickerService service;

    public TickerController(TickerService service) {
        this.service = service;
    }

    @Operation(
            summary = "Listar todos os tickers e suas cotações",
            description = "Retorna todos os tickers da B3 (ações, FIIs, ETFs, BDRs e units) com último preço, variação percentual, "
                    + "volume e valor de mercado, ordenados alfabeticamente. Busca todas as páginas da brapi automaticamente "
                    + "e utiliza cache para reduzir chamadas externas. Para a cotação detalhada de um ativo, use GET /api/cotacoes/{ticker}.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista completa de tickers e cotações retornada"),
        @ApiResponse(responseCode = "429", description = "Limite de requisições excedido", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "502", description = "Falha na comunicação com a brapi", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping
    public List<TickerCotacaoResponse> listarTodos() {
        return service.listarTodos();
    }
}
