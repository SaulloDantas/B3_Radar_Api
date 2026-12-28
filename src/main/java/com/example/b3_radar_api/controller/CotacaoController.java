package com.example.b3_radar_api.controller;

import com.example.b3_radar_api.dto.CotacaoResponse;
import com.example.b3_radar_api.dto.DividendoResponse;
import com.example.b3_radar_api.dto.HistoricoPrecoResponse;
import com.example.b3_radar_api.service.CotacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cotacoes")
@Tag(name = "Cotações", description = "Consulta de cotações atuais, histórico de preços e dividendos da B3")
public class CotacaoController {

    private static final String TICKER = "(?:\\^[A-Za-z0-9]{2,8}|[A-Za-z0-9]{4,7}(?:\\.[A-Za-z0-9]{1,4})?)";
    private static final String RANGE = "1d|2d|5d|7d|1mo|3mo|6mo|1y|2y|5y|10y|ytd|max";
    private static final String INTERVAL = "1m|2m|5m|15m|30m|60m|90m|1h|1d|5d|1wk|1mo|3mo";

    private final CotacaoService service;

    public CotacaoController(CotacaoService service) {
        this.service = service;
    }

    @Operation(summary = "Buscar cotação de um ativo", description = "Retorna a cotação atual ou último fechamento de um ticker da B3.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cotação encontrada"),
        @ApiResponse(responseCode = "400", description = "Ticker inválido", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "404", description = "Ativo não encontrado", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "429", description = "Limite de requisições excedido", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "502", description = "Falha na comunicação com a brapi", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/{ticker}")
    public CotacaoResponse buscar(
            @Parameter(description = "Código do ativo ou índice na B3 (ex.: PETR4, IFIX.SA, ^BVSP)", example = "PETR4")
            @PathVariable @Pattern(regexp = TICKER) String ticker) {
        return service.buscar(ticker);
    }

    // Quantidade de tickers por chamada depende do plano da brapi
    @Operation(summary = "Buscar cotações em lote", description = "Retorna cotações para até 10 tickers separados por vírgula. A ordem e duplicatas são normalizadas para reaproveitar cache.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cotações encontradas"),
        @ApiResponse(responseCode = "400", description = "Lista de tickers inválida", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "404", description = "Nenhuma cotação encontrada", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "429", description = "Limite de requisições excedido", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "502", description = "Falha na comunicação com a brapi", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping
    public List<CotacaoResponse> listar(
            @Parameter(description = "Tickers ou índices separados por vírgula (máx. 10)", example = "PETR4,^BVSP,IFIX.SA")
            @RequestParam @Pattern(regexp = TICKER + "(," + TICKER + "){0,9}") String symbols) {
        return service.listar(symbols);
    }

    @Operation(
            summary = "Buscar histórico de preços",
            description = "Retorna a série histórica OHLCV de um ativo ou índice da B3 para gráficos e análises. "
                    + "A brapi determina a disponibilidade de cada combinação de range e interval conforme o plano. "
                    + "A ordem dos pontos segue a brapi.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Histórico encontrado"),
        @ApiResponse(responseCode = "400", description = "Parâmetros inválidos", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "404", description = "Histórico não encontrado", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "429", description = "Limite de requisições excedido", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "502", description = "Falha na comunicação com a brapi", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/{ticker}/historico")
    public HistoricoPrecoResponse historico(
            @Parameter(description = "Código do ativo ou índice na B3 (ex.: PETR4, IFIX.SA, ^BVSP)", example = "PETR4")
            @PathVariable @Pattern(regexp = TICKER) String ticker,
            @Parameter(description = "Janela temporal", example = "1mo")
            @RequestParam(defaultValue = "1mo") @Pattern(regexp = RANGE) String range,
            @Parameter(description = "Intervalo entre candles", example = "1d")
            @RequestParam(defaultValue = "1d") @Pattern(regexp = INTERVAL) String interval) {
        return service.buscarHistorico(ticker, range, interval);
    }

    @Operation(summary = "Buscar histórico de dividendos", description = "Retorna os proventos em dinheiro (dividendos e JCP) distribuídos por um ativo da B3.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Dividendos encontrados"),
        @ApiResponse(responseCode = "400", description = "Ticker inválido", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "404", description = "Ativo não encontrado", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "429", description = "Limite de requisições excedido", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(responseCode = "502", description = "Falha na comunicação com a brapi", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/{ticker}/dividendos")
    public DividendoResponse dividendos(
            @Parameter(description = "Código do ativo ou índice na B3 (ex.: PETR4, IFIX.SA, ^BVSP)", example = "PETR4")
            @PathVariable @Pattern(regexp = TICKER) String ticker) {
        return service.buscarDividendos(ticker);
    }
}
