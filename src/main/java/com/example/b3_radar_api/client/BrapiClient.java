package com.example.b3_radar_api.client;

import com.example.b3_radar_api.exception.BrapiException;
import com.example.b3_radar_api.exception.CotacaoNaoEncontradaException;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriBuilder;

@Component
public class BrapiClient {

    private final RestClient restClient;

    public BrapiClient(RestClient brapiRestClient) {
        this.restClient = brapiRestClient;
    }

    public BrapiQuoteResponse buscarCotacoes(String symbols) {
        return executar(symbols, () -> restClient.get()
                .uri(uri -> uri.path("/api/v2/stocks/quote")
                        .queryParam("symbols", symbols)
                        .build())
                .retrieve()
                .body(BrapiQuoteResponse.class));
    }

    public BrapiHistoricalResponse buscarHistorico(String symbol, String range, String interval) {
        return executar(symbol, () -> restClient.get()
                .uri(uri -> uri.path("/api/v2/stocks/historical")
                        .queryParam("symbols", symbol)
                        .queryParam("range", range)
                        .queryParam("interval", interval)
                        .build())
                .retrieve()
                .body(BrapiHistoricalResponse.class));
    }

    public BrapiDividendsResponse buscarDividendos(String symbol) {
        return executar(symbol, () -> restClient.get()
                .uri(uri -> uri.path("/api/v2/stocks/dividends")
                        .queryParam("symbols", symbol)
                        .build())
                .retrieve()
                .body(BrapiDividendsResponse.class));
    }

    public BrapiTickerListResponse listarTickers(Integer page, Integer limit) {
        return listarTickers(BrapiTickerFiltros.pagina(page, limit));
    }

    public BrapiTickerListResponse listarTickers(BrapiTickerFiltros filtros) {
        return executar("lista de tickers", () -> restClient.get()
                .uri(uri -> {
                    UriBuilder builder = uri.path("/api/v2/tickers");
                    adicionarQuery(builder, "search", filtros.search());
                    adicionarQuery(builder, "type", filtros.type());
                    adicionarQuery(builder, "subType", filtros.subType());
                    adicionarQuery(builder, "sector", filtros.sector());
                    adicionarQuery(builder, "subsector", filtros.subsector());
                    adicionarQuery(builder, "bdrType", filtros.bdrType());
                    adicionarQuery(builder, "isin", filtros.isin());
                    adicionarQuery(builder, "sortBy", filtros.sortBy());
                    adicionarQuery(builder, "sortOrder", filtros.sortOrder());
                    if (filtros.page() != null) {
                        builder.queryParam("page", filtros.page());
                    }
                    if (filtros.limit() != null) {
                        builder.queryParam("limit", filtros.limit());
                    }
                    return builder.build();
                })
                .retrieve()
                .body(BrapiTickerListResponse.class));
    }

    private void adicionarQuery(UriBuilder builder, String nome, String valor) {
        if (StringUtils.hasText(valor)) {
            builder.queryParam(nome, valor.trim());
        }
    }

    private <T> T executar(String recurso, Supplier<T> chamada) {
        try {
            return chamada.get();
        } catch (HttpClientErrorException.BadRequest e) {
            throw new BrapiException(HttpStatus.BAD_REQUEST, "Parâmetros inválidos rejeitados pela brapi", e);
        } catch (HttpClientErrorException.NotFound e) {
            throw new CotacaoNaoEncontradaException(recurso);
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new BrapiException(HttpStatus.BAD_GATEWAY, "Token da brapi ausente ou inválido", e);
        } catch (HttpClientErrorException.Forbidden e) {
            throw new BrapiException(HttpStatus.FORBIDDEN, "Recurso não permitido pelo plano atual da brapi", e);
        } catch (HttpClientErrorException.TooManyRequests e) {
            throw new BrapiException(HttpStatus.TOO_MANY_REQUESTS, "Limite de requisições da brapi atingido", e);
        } catch (RestClientException e) {
            throw new BrapiException(HttpStatus.BAD_GATEWAY, "Falha ao consultar a brapi", e);
        }
    }
}
