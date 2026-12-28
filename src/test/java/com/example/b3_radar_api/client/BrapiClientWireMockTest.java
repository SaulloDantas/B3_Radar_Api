package com.example.b3_radar_api.client;

import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.b3_radar_api.exception.BrapiException;
import com.example.b3_radar_api.exception.CotacaoNaoEncontradaException;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

class BrapiClientWireMockTest {

    @RegisterExtension
    static WireMockExtension wiremock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private BrapiClient client;

    @BeforeEach
    void setUp() {
        RestClient restClient = RestClient.builder()
                .baseUrl(wiremock.baseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer test-token")
                .build();
        client = new BrapiClient(restClient);
    }

    @Test
    void deveBuscarCotacoesEnviandoTokenEDesserializandoResposta() {
        wiremock.stubFor(get(urlPathEqualTo("/api/v2/stocks/quote"))
                .withQueryParam("symbols", equalTo("PETR4"))
                .withHeader(HttpHeaders.AUTHORIZATION, equalTo("Bearer test-token"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                                {
                                  "results": [
                                    {
                                      "symbol": "PETR4",
                                      "data": {
                                        "shortName": "PETROBRAS PN",
                                        "currency": "BRL",
                                        "regularMarketPrice": 41.18,
                                        "regularMarketChange": -0.58,
                                        "regularMarketChangePercent": -1.39,
                                        "regularMarketOpen": 41.18,
                                        "regularMarketDayHigh": 41.53,
                                        "regularMarketDayLow": 40.82,
                                        "regularMarketPreviousClose": 41.76,
                                        "regularMarketVolume": 34024700,
                                        "marketCap": null,
                                        "regularMarketTime": "2026-06-14T05:15:42.000Z",
                                        "logourl": "https://icons.brapi.dev/icons/PETR4.svg"
                                      }
                                    }
                                  ]
                                }
                                """)));

        BrapiQuoteResponse resposta = client.buscarCotacoes("PETR4");

        assertThat(resposta.results()).hasSize(1);
        assertThat(resposta.results().getFirst().symbol()).isEqualTo("PETR4");
        assertThat(resposta.results().getFirst().data().regularMarketPrice()).isEqualByComparingTo("41.18");
        assertThat(resposta.results().getFirst().data().shortName()).isEqualTo("PETROBRAS PN");
        assertThat(resposta.results().getFirst().data().regularMarketVolume()).isEqualTo(34_024_700L);
    }

    @Test
    void deveBuscarCotacoesSemTokenQuandoNaoConfigurado() {
        RestClient restClientSemToken = RestClient.builder()
                .baseUrl(wiremock.baseUrl())
                .build();
        BrapiClient clientSemToken = new BrapiClient(restClientSemToken);

        wiremock.stubFor(get(urlPathEqualTo("/api/v2/stocks/quote"))
                .withQueryParam("symbols", equalTo("PETR4"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("{\"results\": []}")));

        clientSemToken.buscarCotacoes("PETR4");

        wiremock.verify(getRequestedFor(urlPathEqualTo("/api/v2/stocks/quote"))
                .withHeader(HttpHeaders.AUTHORIZATION, absent()));
    }

    @Test
    void deveBuscarHistoricoDePrecos() {
        wiremock.stubFor(get(urlPathEqualTo("/api/v2/stocks/historical"))
                .withQueryParam("symbols", equalTo("PETR4"))
                .withQueryParam("range", equalTo("1mo"))
                .withQueryParam("interval", equalTo("1m"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                                {
                                  "results": [
                                    {
                                      "symbol": "PETR4",
                                      "currency": "BRL",
                                      "data": {
                                        "historicalDataPrice": [
                                          {
                                            "date": 1717113600,
                                            "open": 37.20,
                                            "high": 37.85,
                                            "low": 37.10,
                                            "close": 37.60,
                                            "volume": 45890200,
                                            "adjustedClose": 36.10
                                          }
                                        ]
                                      }
                                    }
                                  ]
                                }
                                """)));

        BrapiHistoricalResponse resposta = client.buscarHistorico("PETR4", "1mo", "1m");

        assertThat(resposta.results()).hasSize(1);
        assertThat(resposta.results().getFirst().data().historicalDataPrice()).hasSize(1);
        assertThat(resposta.results().getFirst().data().historicalDataPrice().getFirst().adjustedClose())
                .isEqualByComparingTo("36.10");
    }

    @Test
    void deveBuscarDividendos() {
        wiremock.stubFor(get(urlPathEqualTo("/api/v2/stocks/dividends"))
                .withQueryParam("symbols", equalTo("ITSA4"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                                {
                                  "results": [
                                    {
                                      "symbol": "ITSA4",
                                      "data": {
                                        "cashDividends": [
                                          {
                                            "assetIssued": "BRITSAACNPR7",
                                            "paymentDate": "2026-10-01T03:00:00.000Z",
                                            "rate": 0.024242,
                                            "relatedTo": "2T2026",
                                            "approvedOn": null,
                                            "isinCode": "BRITSAACNPR7",
                                            "label": "JCP",
                                            "lastDatePrior": "2026-08-31T03:00:00.000Z"
                                          }
                                        ]
                                      }
                                    }
                                  ]
                                }
                                """)));

        BrapiDividendsResponse resposta = client.buscarDividendos("ITSA4");

        assertThat(resposta.results().getFirst().data().cashDividends()).hasSize(1);
        assertThat(resposta.results().getFirst().data().cashDividends().getFirst().label()).isEqualTo("JCP");
    }

    @Test
    void deveListarTickersComTodosOsFiltrosEDesserializarCamposCompletos() {
        wiremock.stubFor(get(urlPathEqualTo("/api/v2/tickers"))
                .withQueryParam("search", equalTo("petr"))
                .withQueryParam("type", equalTo("stock"))
                .withQueryParam("subType", equalTo("stock"))
                .withQueryParam("sector", equalTo("Energy Minerals"))
                .withQueryParam("subsector", equalTo("Petróleo, Gás e Biocombustíveis"))
                .withQueryParam("bdrType", absent())
                .withQueryParam("isin", equalTo("BRPETRACNPR6"))
                .withQueryParam("sortBy", equalTo("volume"))
                .withQueryParam("sortOrder", equalTo("asc"))
                .withQueryParam("limit", equalTo("10"))
                .withQueryParam("page", equalTo("1"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                                {
                                  "results": [
                                    {
                                      "symbol": "PETR4",
                                      "isin": "BRPETRACNPR6",
                                      "name": "PETROLEO BRASILEIRO S.A. PETROBRAS",
                                      "longName": "Petroleo Brasileiro SA Petrobras Preference Shares",
                                      "assetType": "stock",
                                      "subType": "stock",
                                      "exchange": "B3",
                                      "currency": "BRL",
                                      "sector": "Energy Minerals",
                                      "subsector": "Petróleo, Gás e Biocombustíveis",
                                      "b3Classification": {
                                        "sector": "Petróleo, Gás e Biocombustíveis",
                                        "subsector": "Petróleo, Gás e Biocombustíveis",
                                        "segment": "Exploração, Refino e Distribuição"
                                      },
                                      "isActive": true,
                                      "logoUrl": "https://icons.brapi.dev/icons/PETR4.svg",
                                      "bdrRatio": null,
                                      "bdrType": null,
                                      "bdrClassification": null,
                                      "quote": {
                                        "lastPrice": 38.50,
                                        "changePercent": 1.25,
                                        "volume": 34024700,
                                        "marketCap": 502000000000
                                      }
                                    }
                                  ],
                                  "facets": {
                                    "sectors": ["Energy Minerals", "Finance"],
                                    "subsectors": ["Petróleo, Gás e Biocombustíveis"],
                                    "assetTypes": ["stock", "fund", "bdr"],
                                    "subTypes": ["stock", "unit", "fii", "etf", "bdr"]
                                  },
                                  "pagination": {
                                    "page": 1,
                                    "limit": 10,
                                    "totalItems": 1,
                                    "totalPages": 1,
                                    "hasNextPage": false
                                  }
                                }
                                """)));

        BrapiTickerListResponse resposta = client.listarTickers(new BrapiTickerFiltros(
                "petr", "stock", "stock", "Energy Minerals", "Petróleo, Gás e Biocombustíveis",
                null, "BRPETRACNPR6", "volume", "asc", 1, 10));

        assertThat(resposta.results()).hasSize(1);
        BrapiTickerListResponse.TickerItem item = resposta.results().getFirst();
        assertThat(item.isin()).isEqualTo("BRPETRACNPR6");
        assertThat(item.isActive()).isTrue();
        assertThat(item.b3Classification().segment()).isEqualTo("Exploração, Refino e Distribuição");
        assertThat(item.quote().marketCap()).isEqualByComparingTo("502000000000");
        assertThat(resposta.facets().sectors()).containsExactly("Energy Minerals", "Finance");
        assertThat(resposta.facets().subTypes()).containsExactly("stock", "unit", "fii", "etf", "bdr");
        assertThat(resposta.pagination().totalItems()).isEqualTo(1);
    }

    @Test
    void deveListarTickersComResumoDeCotacao() {
        wiremock.stubFor(get(urlPathEqualTo("/api/v2/tickers"))
                .withQueryParam("page", equalTo("1"))
                .withQueryParam("limit", equalTo("2000"))
                .withHeader(HttpHeaders.AUTHORIZATION, equalTo("Bearer test-token"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("""
                                {
                                  "results": [
                                    {
                                      "symbol": "PETR4",
                                      "name": "PETROBRAS PN",
                                      "longName": "Petróleo Brasileiro S.A.",
                                      "assetType": "stock",
                                      "subType": "stock",
                                      "currency": "BRL",
                                      "sector": "Energy Minerals",
                                      "subsector": "Oil & Gas",
                                      "logoUrl": "https://icons.brapi.dev/icons/PETR4.svg",
                                      "quote": {
                                        "lastPrice": 38.50,
                                        "changePercent": 1.25,
                                        "volume": 34024700,
                                        "marketCap": 502000000000
                                      }
                                    }
                                  ],
                                  "indexes": [{"symbol": "^BVSP", "name": "IBOVESPA"}],
                                  "pagination": {
                                    "page": 1,
                                    "limit": 2000,
                                    "totalItems": 2510,
                                    "totalPages": 2,
                                    "hasNextPage": true
                                  }
                                }
                                """)));

        BrapiTickerListResponse resposta = client.listarTickers(1, 2000);

        assertThat(resposta.results()).hasSize(1);
        assertThat(resposta.results().getFirst().symbol()).isEqualTo("PETR4");
        assertThat(resposta.results().getFirst().quote().lastPrice()).isEqualByComparingTo("38.50");
        assertThat(resposta.results().getFirst().quote().volume()).isEqualTo(34_024_700L);
        assertThat(resposta.results().getFirst().quote().marketCap()).isEqualByComparingTo("502000000000");
        assertThat(resposta.pagination().hasNextPage()).isTrue();
        assertThat(resposta.pagination().totalPages()).isEqualTo(2);
    }

    @Test
    void deveBuscarCotacoesDeIndiceComCircunflexoCodificadoNaUrl() {
        wiremock.stubFor(get(urlPathEqualTo("/api/v2/stocks/quote"))
                .withQueryParam("symbols", equalTo("^BVSP"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .withBody("{\"results\": []}")));

        client.buscarCotacoes("^BVSP");

        wiremock.verify(getRequestedFor(urlPathEqualTo("/api/v2/stocks/quote"))
                .withQueryParam("symbols", equalTo("^BVSP")));
    }

    @Test
    void deveMapear400ParaBadRequest() {
        wiremock.stubFor(get(urlPathEqualTo("/api/v2/stocks/historical"))
                .withQueryParam("range", equalTo("10y"))
                .withQueryParam("interval", equalTo("1m"))
                .willReturn(aResponse().withStatus(400)));

        assertThatThrownBy(() -> client.buscarHistorico("PETR4", "10y", "1m"))
                .isInstanceOf(BrapiException.class)
                .satisfies(e -> assertThat(((BrapiException) e).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        wiremock.verify(getRequestedFor(urlPathEqualTo("/api/v2/stocks/historical"))
                .withQueryParam("range", equalTo("10y"))
                .withQueryParam("interval", equalTo("1m")));
    }

    @Test
    void deveLancarCotacaoNaoEncontradaEm404() {
        wiremock.stubFor(get(urlPathEqualTo("/api/v2/stocks/quote"))
                .withQueryParam("symbols", equalTo("XXXX9"))
                .willReturn(aResponse().withStatus(404)));

        assertThatThrownBy(() -> client.buscarCotacoes("XXXX9"))
                .isInstanceOf(CotacaoNaoEncontradaException.class);
    }

    @Test
    void deveMapear401ParaBadGateway() {
        wiremock.stubFor(get(urlPathEqualTo("/api/v2/stocks/quote"))
                .willReturn(aResponse().withStatus(401)));

        assertThatThrownBy(() -> client.buscarCotacoes("PETR4"))
                .isInstanceOf(BrapiException.class)
                .satisfies(e -> assertThat(((BrapiException) e).getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void deveMapear403ParaForbidden() {
        wiremock.stubFor(get(urlPathEqualTo("/api/v2/stocks/quote"))
                .willReturn(aResponse().withStatus(403)));

        assertThatThrownBy(() -> client.buscarCotacoes("PETR4"))
                .isInstanceOf(BrapiException.class)
                .satisfies(e -> assertThat(((BrapiException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void deveMapear429ParaTooManyRequests() {
        wiremock.stubFor(get(urlPathEqualTo("/api/v2/stocks/quote"))
                .willReturn(aResponse().withStatus(429)));

        assertThatThrownBy(() -> client.buscarCotacoes("PETR4"))
                .isInstanceOf(BrapiException.class)
                .satisfies(e -> assertThat(((BrapiException) e).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
    }

    @Test
    void deveMapear500ParaBadGateway() {
        wiremock.stubFor(get(urlPathEqualTo("/api/v2/stocks/quote"))
                .willReturn(aResponse().withStatus(500)));

        assertThatThrownBy(() -> client.buscarCotacoes("PETR4"))
                .isInstanceOf(BrapiException.class)
                .satisfies(e -> assertThat(((BrapiException) e).getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }
}
