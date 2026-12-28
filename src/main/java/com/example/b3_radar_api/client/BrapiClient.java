package com.example.b3_radar_api.client;

import com.example.b3_radar_api.exception.BrapiException;
import com.example.b3_radar_api.exception.CotacaoNaoEncontradaException;
import java.util.Optional;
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

    public BrapiAssetListResponse listarAtivos(
            String search, String type, String sector, String sortBy, Integer limit, Integer page) {
        return executar("listagem de ativos", () -> restClient.get()
                .uri(uri -> {
                    UriBuilder builder = uri.path("/api/quote/list");
                    if (StringUtils.hasText(search)) {
                        builder.queryParam("search", search.trim());
                    }
                    if (StringUtils.hasText(type)) {
                        builder.queryParam("type", type.trim());
                    }
                    if (StringUtils.hasText(sector)) {
                        builder.queryParam("sector", sector.trim());
                    }
                    if (StringUtils.hasText(sortBy)) {
                        builder.queryParam("sortBy", sortBy.trim());
                    }
                    Optional.ofNullable(limit).ifPresent(v -> builder.queryParam("limit", v));
                    Optional.ofNullable(page).ifPresent(v -> builder.queryParam("page", v));
                    return builder.build();
                })
                .retrieve()
                .body(BrapiAssetListResponse.class));
    }

    public BrapiTickerListResponse listarTickers(Integer page, Integer limit) {
        return executar("lista de tickers", () -> restClient.get()
                .uri(uri -> {
                    UriBuilder builder = uri.path("/api/v2/tickers");
                    Optional.ofNullable(page).ifPresent(v -> builder.queryParam("page", v));
                    Optional.ofNullable(limit).ifPresent(v -> builder.queryParam("limit", v));
                    return builder.build();
                })
                .retrieve()
                .body(BrapiTickerListResponse.class));
    }

    private <T> T executar(String recurso, Supplier<T> chamada) {
        try {
            return chamada.get();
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
