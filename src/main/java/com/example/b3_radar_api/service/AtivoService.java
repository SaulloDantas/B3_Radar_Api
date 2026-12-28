package com.example.b3_radar_api.service;

import com.example.b3_radar_api.client.BrapiClient;
import com.example.b3_radar_api.client.BrapiTickerFiltros;
import com.example.b3_radar_api.client.BrapiTickerListResponse;
import com.example.b3_radar_api.config.CacheConfig;
import com.example.b3_radar_api.dto.AtivoResumoResponse;
import com.example.b3_radar_api.dto.FacetasResponse;
import com.example.b3_radar_api.dto.ListaAtivosResponse;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AtivoService {

    private final BrapiClient brapiClient;

    public AtivoService(BrapiClient brapiClient) {
        this.brapiClient = brapiClient;
    }

    @Cacheable(
            cacheNames = CacheConfig.CACHE_ATIVOS,
            key = "T(java.lang.String).format('%s|%s|%s|%s|%s|%s|%s|%s|%s|%s|%s', "
                    + "#search == null ? '' : #search.trim().toUpperCase(T(java.util.Locale).ROOT), "
                    + "#type == null ? '' : #type.trim().toLowerCase(T(java.util.Locale).ROOT), "
                    + "#subType == null ? '' : #subType.trim().toLowerCase(T(java.util.Locale).ROOT), "
                    + "#sector == null ? '' : #sector.trim().toLowerCase(T(java.util.Locale).ROOT), "
                    + "#subsector == null ? '' : #subsector.trim().toLowerCase(T(java.util.Locale).ROOT), "
                    + "#bdrType == null ? '' : #bdrType.trim().toLowerCase(T(java.util.Locale).ROOT), "
                    + "#isin == null ? '' : #isin.trim().toUpperCase(T(java.util.Locale).ROOT), "
                    + "#sortBy == null ? '' : #sortBy.trim(), "
                    + "#sortOrder == null ? '' : #sortOrder.trim().toLowerCase(T(java.util.Locale).ROOT), "
                    + "#limit, #page)")
    public ListaAtivosResponse listar(
            String search,
            String type,
            String subType,
            String sector,
            String subsector,
            String bdrType,
            String isin,
            String sortBy,
            String sortOrder,
            Integer limit,
            Integer page) {
        BrapiTickerFiltros filtros = new BrapiTickerFiltros(
                search, type, subType, sector, subsector, bdrType, isin, sortBy, sortOrder, page, limit);
        BrapiTickerListResponse resposta = brapiClient.listarTickers(filtros);

        if (resposta == null || resposta.results() == null) {
            return new ListaAtivosResponse(List.of(), page, 0, limit, 0, false);
        }

        List<AtivoResumoResponse> ativos = resposta.results().stream()
                .filter(Objects::nonNull)
                .map(AtivoService::paraResposta)
                .toList();

        BrapiTickerListResponse.Pagination paginacao = resposta.pagination();
        Integer totalPaginas = paginacao != null ? paginacao.totalPages() : null;
        Integer totalItens = paginacao != null ? paginacao.totalItems() : ativos.size();

        return new ListaAtivosResponse(
                ativos,
                paginacao != null && paginacao.page() != null ? paginacao.page() : page,
                totalPaginas != null ? totalPaginas : 0,
                paginacao != null && paginacao.limit() != null ? paginacao.limit() : limit,
                totalItens != null ? totalItens : 0,
                paginacao != null && Boolean.TRUE.equals(paginacao.hasNextPage()));
    }

    @Cacheable(cacheNames = CacheConfig.CACHE_SETORES, key = "'todos'")
    public List<String> listarSetores() {
        BrapiTickerListResponse resposta = brapiClient.listarTickers(BrapiTickerFiltros.pagina(1, 1));
        BrapiTickerListResponse.Facets facets = facetas(resposta);
        return limparLista(facets != null ? facets.sectors() : null);
    }

    @Cacheable(cacheNames = CacheConfig.CACHE_SETORES, key = "'facetas'")
    public FacetasResponse listarFacetas() {
        BrapiTickerListResponse resposta = brapiClient.listarTickers(BrapiTickerFiltros.pagina(1, 1));
        BrapiTickerListResponse.Facets facets = facetas(resposta);
        return new FacetasResponse(
                limparLista(facets != null ? facets.sectors() : null),
                limparLista(facets != null ? facets.subsectors() : null),
                limparLista(facets != null ? facets.assetTypes() : null),
                limparLista(facets != null ? facets.subTypes() : null));
    }

    private static BrapiTickerListResponse.Facets facetas(BrapiTickerListResponse resposta) {
        return resposta != null ? resposta.facets() : null;
    }

    private static List<String> limparLista(List<String> valores) {
        if (valores == null) {
            return List.of();
        }
        return valores.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .sorted((a, b) -> a.toLowerCase(Locale.ROOT).compareTo(b.toLowerCase(Locale.ROOT)))
                .toList();
    }

    private static AtivoResumoResponse paraResposta(BrapiTickerListResponse.TickerItem item) {
        BrapiTickerListResponse.QuoteSummary quote = item.quote();
        BrapiTickerListResponse.Classification classificacao = item.b3Classification();
        String ticker = item.symbol() != null ? item.symbol().trim().toUpperCase(Locale.ROOT) : null;
        String nome = StringUtils.hasText(item.name()) ? item.name() : item.longName();

        return new AtivoResumoResponse(
                ticker,
                nome,
                quote != null ? quote.lastPrice() : null,
                quote != null ? quote.changePercent() : null,
                quote != null ? quote.volume() : null,
                quote != null ? quote.marketCap() : null,
                item.sector(),
                item.subsector(),
                item.assetType(),
                item.subType(),
                item.logoUrl(),
                item.isin(),
                item.longName(),
                item.currency(),
                item.exchange(),
                item.isActive(),
                item.bdrRatio(),
                item.bdrType(),
                classificacao != null
                        ? new AtivoResumoResponse.ClassificacaoB3(
                                classificacao.sector(), classificacao.subsector(), classificacao.segment())
                        : null);
    }
}
