package com.example.b3_radar_api.service;

import com.example.b3_radar_api.client.BrapiClient;
import com.example.b3_radar_api.client.BrapiDividendsResponse;
import com.example.b3_radar_api.client.BrapiHistoricalResponse;
import com.example.b3_radar_api.client.BrapiQuoteResponse;
import com.example.b3_radar_api.config.CacheConfig;
import com.example.b3_radar_api.dto.CotacaoResponse;
import com.example.b3_radar_api.dto.DividendoResponse;
import com.example.b3_radar_api.dto.HistoricoPrecoResponse;
import com.example.b3_radar_api.exception.CotacaoNaoEncontradaException;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class CotacaoService {

    private final BrapiClient brapiClient;

    public CotacaoService(BrapiClient brapiClient) {
        this.brapiClient = brapiClient;
    }

    @Cacheable(
            cacheNames = CacheConfig.CACHE_COTACOES,
            key = "'ticker:' + T(com.example.b3_radar_api.service.CotacaoService).normalizarTicker(#ticker)")
    public CotacaoResponse buscar(String ticker) {
        String normalizado = normalizarTicker(ticker);
        return consultarCotacoes(normalizado).getFirst();
    }

    @Cacheable(
            cacheNames = CacheConfig.CACHE_COTACOES,
            key = "'lista:' + T(com.example.b3_radar_api.service.CotacaoService).normalizarSimbolos(#symbols)")
    public List<CotacaoResponse> listar(String symbols) {
        String normalizados = normalizarSimbolos(symbols);
        return consultarCotacoes(normalizados);
    }

    @Cacheable(
            cacheNames = CacheConfig.CACHE_HISTORICO,
            key = "T(com.example.b3_radar_api.service.CotacaoService).normalizarTicker(#ticker) + ':' + #range + ':' + #interval")
    public HistoricoPrecoResponse buscarHistorico(String ticker, String range, String interval) {
        String normalizado = normalizarTicker(ticker);
        BrapiHistoricalResponse resposta = brapiClient.buscarHistorico(normalizado, range, interval);

        if (resposta == null || resposta.results() == null || resposta.results().isEmpty()) {
            throw new CotacaoNaoEncontradaException(normalizado);
        }

        BrapiHistoricalResponse.Result resultado = resposta.results().getFirst();
        if (resultado.data() == null
                || resultado.data().historicalDataPrice() == null
                || resultado.data().historicalDataPrice().isEmpty()) {
            throw new CotacaoNaoEncontradaException(normalizado);
        }

        List<HistoricoPrecoResponse.PontoHistorico> precos = resultado.data().historicalDataPrice().stream()
                .map(p -> new HistoricoPrecoResponse.PontoHistorico(
                        p.date() != null ? Instant.ofEpochSecond(p.date()) : null,
                        p.open(),
                        p.high(),
                        p.low(),
                        p.close(),
                        p.adjustedClose(),
                        p.volume()))
                .toList();

        return new HistoricoPrecoResponse(
                resultado.symbol() != null ? resultado.symbol() : normalizado,
                resultado.currency(),
                range,
                interval,
                precos);
    }

    @Cacheable(
            cacheNames = CacheConfig.CACHE_DIVIDENDOS,
            key = "T(com.example.b3_radar_api.service.CotacaoService).normalizarTicker(#ticker)")
    public DividendoResponse buscarDividendos(String ticker) {
        String normalizado = normalizarTicker(ticker);
        BrapiDividendsResponse resposta = brapiClient.buscarDividendos(normalizado);

        if (resposta == null || resposta.results() == null || resposta.results().isEmpty()) {
            throw new CotacaoNaoEncontradaException(normalizado);
        }

        BrapiDividendsResponse.Result resultado = resposta.results().getFirst();
        List<BrapiDividendsResponse.CashDividend> cashDividends =
                resultado.data() != null && resultado.data().cashDividends() != null
                        ? resultado.data().cashDividends()
                        : List.of();

        List<DividendoResponse.ProventoResponse> proventos = cashDividends.stream()
                .map(d -> new DividendoResponse.ProventoResponse(
                        d.label(),
                        d.rate(),
                        d.paymentDate(),
                        d.lastDatePrior(),
                        d.approvedOn(),
                        d.relatedTo(),
                        d.isinCode()))
                .toList();

        return new DividendoResponse(
                resultado.symbol() != null ? resultado.symbol() : normalizado,
                proventos);
    }

    public static String normalizarTicker(String ticker) {
        return ticker.trim().toUpperCase(Locale.ROOT);
    }

    public static String normalizarSimbolos(String symbols) {
        return Arrays.stream(symbols.split(","))
                .map(CotacaoService::normalizarTicker)
                .filter(s -> !s.isEmpty())
                .distinct()
                .sorted()
                .collect(Collectors.joining(","));
    }

    private List<CotacaoResponse> consultarCotacoes(String normalizados) {
        BrapiQuoteResponse resposta = brapiClient.buscarCotacoes(normalizados);

        if (resposta == null || resposta.results() == null) {
            throw new CotacaoNaoEncontradaException(normalizados);
        }

        List<CotacaoResponse> cotacoes = resposta.results().stream()
                .filter(r -> r.data() != null)
                .map(this::paraCotacaoResponse)
                .toList();

        if (cotacoes.isEmpty()) {
            throw new CotacaoNaoEncontradaException(normalizados);
        }

        return cotacoes;
    }

    private CotacaoResponse paraCotacaoResponse(BrapiQuoteResponse.Result result) {
        BrapiQuoteResponse.Data d = result.data();
        String nome = d.shortName() != null ? d.shortName() : d.longName();
        return new CotacaoResponse(
                result.symbol(),
                d.currency(),
                d.regularMarketPrice(),
                d.regularMarketChangePercent(),
                d.regularMarketTime(),
                nome,
                d.regularMarketChange(),
                d.regularMarketOpen(),
                d.regularMarketDayHigh(),
                d.regularMarketDayLow(),
                d.regularMarketPreviousClose(),
                d.regularMarketVolume(),
                d.marketCap(),
                d.logourl());
    }
}
