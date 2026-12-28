package com.example.b3_radar_api.service;

import com.example.b3_radar_api.client.BrapiAssetListResponse;
import com.example.b3_radar_api.client.BrapiClient;
import com.example.b3_radar_api.config.CacheConfig;
import com.example.b3_radar_api.dto.AtivoResumoResponse;
import com.example.b3_radar_api.dto.ListaAtivosResponse;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class AtivoService {

    private final BrapiClient brapiClient;

    public AtivoService(BrapiClient brapiClient) {
        this.brapiClient = brapiClient;
    }

    @Cacheable(
            cacheNames = CacheConfig.CACHE_ATIVOS,
            key = "T(java.lang.String).format('%s|%s|%s|%s|%s|%s', "
                    + "#search == null ? '' : #search.trim().toUpperCase(T(java.util.Locale).ROOT), "
                    + "#type == null ? '' : #type.trim().toLowerCase(T(java.util.Locale).ROOT), "
                    + "#sector == null ? '' : #sector.trim().toLowerCase(T(java.util.Locale).ROOT), "
                    + "#sortBy == null ? '' : #sortBy.trim(), "
                    + "#limit, #page)")
    public ListaAtivosResponse listar(
            String search, String type, String sector, String sortBy, Integer limit, Integer page) {
        BrapiAssetListResponse resposta = brapiClient.listarAtivos(search, type, sector, sortBy, limit, page);

        if (resposta == null || resposta.stocks() == null) {
            return new ListaAtivosResponse(List.of(), page, 0, limit, 0, false);
        }

        List<AtivoResumoResponse> ativos = resposta.stocks().stream()
                .filter(Objects::nonNull)
                .map(s -> new AtivoResumoResponse(
                        s.stock(),
                        s.name(),
                        s.close(),
                        s.change(),
                        s.volume(),
                        s.marketCapBasic(),
                        s.sector(),
                        s.subsector(),
                        s.type(),
                        s.subType(),
                        s.logo()))
                .toList();

        return new ListaAtivosResponse(
                ativos,
                resposta.currentPage() != null ? resposta.currentPage() : page,
                resposta.totalPages(),
                resposta.itemsPerPage() != null ? resposta.itemsPerPage() : limit,
                resposta.totalCount() != null ? resposta.totalCount() : ativos.size(),
                Boolean.TRUE.equals(resposta.hasNextPage()));
    }

    @Cacheable(cacheNames = CacheConfig.CACHE_SETORES, key = "'todos'")
    public List<String> listarSetores() {
        BrapiAssetListResponse resposta = brapiClient.listarAtivos(null, null, null, null, 1, 1);
        if (resposta == null || resposta.availableSectors() == null) {
            return List.of();
        }
        return resposta.availableSectors().stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .sorted((a, b) -> a.toLowerCase(Locale.ROOT).compareTo(b.toLowerCase(Locale.ROOT)))
                .toList();
    }
}
