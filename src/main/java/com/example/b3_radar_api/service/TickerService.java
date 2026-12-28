package com.example.b3_radar_api.service;

import com.example.b3_radar_api.client.BrapiClient;
import com.example.b3_radar_api.client.BrapiTickerListResponse;
import com.example.b3_radar_api.config.CacheConfig;
import com.example.b3_radar_api.dto.TickerCotacaoResponse;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class TickerService {

    static final int LIMITE_POR_PAGINA = 2000;
    private static final int MAX_PAGINAS = 100;

    private final BrapiClient brapiClient;

    public TickerService(BrapiClient brapiClient) {
        this.brapiClient = brapiClient;
    }

    @Cacheable(cacheNames = CacheConfig.CACHE_TICKERS, key = "'todos'")
    public List<TickerCotacaoResponse> listarTodos() {
        Map<String, TickerCotacaoResponse> porTicker = new TreeMap<>();

        int page = 1;
        while (page <= MAX_PAGINAS) {
            BrapiTickerListResponse resposta = brapiClient.listarTickers(page, LIMITE_POR_PAGINA);
            if (resposta == null || resposta.results() == null || resposta.results().isEmpty()) {
                break;
            }

            for (BrapiTickerListResponse.TickerItem item : resposta.results()) {
                if (item == null || !StringUtils.hasText(item.symbol())) {
                    continue;
                }
                String ticker = item.symbol().trim().toUpperCase(Locale.ROOT);
                porTicker.putIfAbsent(ticker, paraResposta(ticker, item));
            }

            if (!temProximaPagina(resposta, page)) {
                break;
            }
            page++;
        }

        return List.copyOf(porTicker.values());
    }

    private boolean temProximaPagina(BrapiTickerListResponse resposta, int paginaAtual) {
        BrapiTickerListResponse.Pagination paginacao = resposta.pagination();
        if (paginacao == null) {
            return resposta.results().size() >= LIMITE_POR_PAGINA;
        }
        if (paginacao.hasNextPage() != null) {
            return paginacao.hasNextPage();
        }
        if (paginacao.totalPages() != null) {
            return paginaAtual < paginacao.totalPages();
        }
        return resposta.results().size() >= LIMITE_POR_PAGINA;
    }

    private TickerCotacaoResponse paraResposta(String ticker, BrapiTickerListResponse.TickerItem item) {
        BrapiTickerListResponse.QuoteSummary quote = item.quote();
        String nome = StringUtils.hasText(item.name()) ? item.name() : item.longName();

        return new TickerCotacaoResponse(
                ticker,
                nome,
                quote != null ? quote.lastPrice() : null,
                quote != null ? quote.changePercent() : null,
                quote != null ? quote.volume() : null,
                quote != null ? quote.marketCap() : null,
                item.currency(),
                item.assetType(),
                item.subType(),
                item.sector(),
                item.subsector(),
                item.logoUrl());
    }
}
