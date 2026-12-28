# B3 Radar API

API REST desenvolvida em **Java 21** e **Spring Boot 4** para consulta de cotações, listagem de tickers, histórico de preços, dividendos e busca de ativos da **B3**, consumindo dados da [brapi.dev](https://brapi.dev/).

## 1. O que é

A **B3 Radar API** é uma camada intermediária (*backend for frontend*) entre aplicações clientes — como frontends web, apps mobile, scripts e automações — e a API da **brapi.dev**.

Em vez de cada cliente chamar a brapi diretamente e precisar conhecer o token de acesso, os detalhes de paginação e os formatos de resposta externos, a aplicação centraliza essas chamadas e entrega um contrato REST próprio, em português, com DTOs imutáveis (`record`), cache em memória, autenticação opcional por API key, controle de requisições (local ou distribuído via Redis), suporte a HTTPS e documentação interativa via Swagger/OpenAPI.

O token da brapi fica somente no servidor e só é enviado à brapi quando configurado.

## 2. Objetivo

- **Proteger credenciais:** esconder o token da brapi do cliente final, evitando vazamento em código frontend ou aplicativos mobile.
- **Simplificar o consumo:** oferecer rotas previsíveis (`/api/...`) com respostas padronizadas e nomes de campos em português.
- **Reduzir custo e latência:** reutilizar respostas por meio de cache Caffeine com TTL específico por domínio, economizando a cota do plano da brapi.
- **Proteger a aplicação:** aplicar autenticação por API key, rate limit por chave/IP com backend local ou distribuído (Redis), HTTPS/HSTS, CORS restritivo, validação de parâmetros e tratamento padronizado de erros (`ProblemDetail`).
- **Facilitar a descoberta de ativos:** permitir tanto a listagem completa de tickers com cotação (`/api/tickers`) quanto busca paginada com filtros (`/api/ativos`).

## 3. Tecnologias

| Categoria | Tecnologia |
| --- | --- |
| Linguagem | Java 21 |
| Framework principal | Spring Boot 4.1.4 (Spring MVC / Web MVC) |
| Cliente HTTP | Spring `RestClient` sobre JDK `HttpClient` (timeouts configuráveis) |
| Cache | Spring Cache + Caffeine (em memória) |
| Rate limit distribuído | Redis + script Lua atômico (`spring-boot-starter-data-redis`), com backend local Caffeine como padrão |
| Segurança | API key (SHA-256 + comparação constant-time), HTTPS/TLS nativo ou via proxy, headers de segurança/HSTS |
| Proxy reverso (exemplo) | nginx + Docker Compose (guia em `deploy/README.md`) |
| Validação | Jakarta Bean Validation (Hibernate Validator) |
| Documentação | SpringDoc OpenAPI 3.0.0 (Swagger UI e OpenAPI JSON) |
| Build | Maven (via Maven Wrapper `mvnw` / `mvnw.cmd`, sem exigir Maven instalado) |
| Serialização | Jackson (`record`s Java, `BigDecimal` e `Instant` ISO-8601) |
| Utilitários | Spring Boot DevTools (ambiente de desenvolvimento) |
| Testes | JUnit, Mockito, AssertJ, MockMvc (`@WebMvcTest`) e WireMock 3.13.3 |

## 4. Funcionalidades e Endpoints

Todos os endpoints usam o método `GET`. Por padrão, não exigem autenticação (modo de desenvolvimento); em produção, habilite `API_KEY_ENABLED=true` para exigir uma API key em `/api/**`, mantendo `/api/status` público.

| Método | Rota | Descrição |
| --- | --- | --- |
| `GET` | `/api/tickers` | Lista todos os tickers da B3 (ações, FIIs, ETFs, BDRs e units) com resumo da cotação, ordenados alfabeticamente e sem paginação |
| `GET` | `/api/cotacoes/{ticker}` | Cotação completa e atualizada (ou último fechamento) de um ativo |
| `GET` | `/api/cotacoes?symbols=PETR4,VALE3` | Cotações em lote para até 10 tickers separados por vírgula |
| `GET` | `/api/cotacoes/{ticker}/historico?range=1mo&interval=1d` | Série histórica de preços (OHLCV) com fechamento ajustado |
| `GET` | `/api/cotacoes/{ticker}/dividendos` | Histórico de proventos em dinheiro (dividendos e JCP) |
| `GET` | `/api/ativos?search=&type=&subType=&sector=&subsector=&bdrType=&isin=&sortBy=volume&sortOrder=desc&limit=20&page=1` | Busca paginada de ativos com filtros por texto, tipo, subtipo, setor, subsetor, tipo de BDR e ISIN, com ordenação |
| `GET` | `/api/ativos/setores` | Lista de setores disponíveis para uso no filtro `sector` |
| `GET` | `/api/ativos/facetas` | Lista de valores disponíveis para os filtros `sector`, `subsector`, `type` e `subType` |
| `GET` | `/api/status` | Health check simples da aplicação (isento de rate limit) |

### Regras e parâmetros por rota

**`GET /api/tickers`**
- Não recebe parâmetros e retorna um array JSON com `ticker`, `nome`, `preco`, `variacaoPercentual`, `volume`, `valorMercado`, `moeda`, `tipo`, `subtipo`, `setor`, `subsetor` e `logoUrl`.
- Percorre automaticamente todas as páginas de `/api/v2/tickers` da brapi (2.000 itens por página), remove duplicatas e ordena por ticker.
- Usa o cache `tickers` (TTL padrão de 2 minutos). Não inclui índices (`^BVSP`, `IFIX.SA` etc.), que a brapi entrega em um campo separado e sem resumo de cotação.

**`GET /api/cotacoes/{ticker}`**
- O `ticker` deve respeitar o padrão `[A-Za-z0-9]{4,7}` (ex.: `PETR4`, `VALE3`, `BOVA11`); letras minúsculas são convertidas para maiúsculas.
- Retorna o objeto completo `CotacaoResponse` (`ticker`, `moeda`, `preco`, `variacaoPercentual`, `dataHora`, `nome`, `variacao`, `abertura`, `maximaDia`, `minimaDia`, `fechamentoAnterior`, `volume`, `valorMercado`, `logoUrl`).

**`GET /api/cotacoes?symbols=...`**
- O parâmetro `symbols` é obrigatório nessa rota e aceita de 1 a 10 tickers válidos separados por vírgula.
- Os símbolos são normalizados (trim, maiúsculas), deduplicados e ordenados antes de consultar/cachear. Assim, `VALE3,PETR4` reutiliza o cache de `PETR4,VALE3`.

**`GET /api/cotacoes/{ticker}/historico`**
- `range` (padrão `1mo`): `1d`, `5d`, `1mo`, `3mo`, `6mo`, `1y`, `2y`, `5y`, `10y`, `ytd` ou `max`.
- `interval` (padrão `1d`): `1m`, `2m`, `5m`, `15m`, `30m`, `60m`, `90m`, `1h`, `1d`, `5d`, `1wk` ou `3mo`.
- Cada ponto contém `dataHora` (UTC), `abertura`, `maxima`, `minima`, `fechamento`, `fechamentoAjustado` e `volume`.

**`GET /api/cotacoes/{ticker}/dividendos`**
- Retorna apenas proventos em dinheiro (`DIVIDENDO`, `JCP` etc.) informados pela brapi, com `tipo`, `valor`, `dataPagamento`, `dataCom`, `dataAprovacao`, `referenteA` e `codigoIsin`.

**`GET /api/ativos`**
- Consome `/api/v2/tickers` da brapi (público, sem token) e expõe todos os filtros desse endpoint.
- `search` (opcional, até 50 caracteres): texto parcial de ticker, nome da empresa ou ticker antigo.
- `type` (opcional): `stock`, `fund` ou `bdr`.
- `subType` (opcional): `stock`, `unit`, `fii`, `etf`, `fi-infra`, `fi-agro`, `fip`, `fidc`, `bdr` ou `warrant`.
- `sector` (opcional, até 80 caracteres): nome do setor conforme retornado por `/api/ativos/facetas`.
- `subsector` (opcional, até 120 caracteres): nome do subsetor conforme retornado por `/api/ativos/facetas`.
- `bdrType` (opcional): `stock`, `reit` ou `etf`; restringe a resposta a BDRs.
- `isin` (opcional): código ISIN completo (12 caracteres, ex.: `BRPETRACNPR6`); retorna também o ticker fracionário.
- `sortBy` (padrão `volume`): `symbol`, `name`, `close`, `change`, `volume` ou `marketCap`.
- `sortOrder` (padrão `desc`): `asc` ou `desc`.
- `limit` (padrão `20`, mínimo `1`, máximo `100`) e `page` (padrão `1`, mínimo `1`).
- Cada item de `ativos` traz `ticker`, `nome`, `nomeLongo`, `preco`, `variacaoPercentual`, `volume`, `valorMercado`, `setor`, `subsetor`, `tipo`, `subtipo`, `logoUrl`, `isin`, `moeda`, `bolsa`, `ativoAtivo`, `proporcaoBdr`, `tipoBdr` e `classificacaoB3` (`setor`, `subsetor`, `segmento`).
- Retorna um objeto paginado com `ativos`, `paginaAtual`, `totalPaginas`, `itensPorPagina`, `totalItens` e `temProximaPagina`.

**`GET /api/ativos/setores` e `GET /api/ativos/facetas`**
- `/api/ativos/setores` retorna os setores disponíveis (`facets.sectors`).
- `/api/ativos/facetas` retorna `setores`, `subsetores`, `tipos` e `subtipos` para uso nos filtros correspondentes.
- Ambos leem `facets` de `/api/v2/tickers`, deduplicam e ordenam os valores, com cache de 12 horas.

### Autenticação por API key

Quando `API_KEY_ENABLED=true`, todas as rotas de `/api/**` (exceto `/api/status` e preflight `OPTIONS`) exigem uma das chaves configuradas em `API_KEYS`, enviada por:

- `X-API-Key: <chave>` (nome configurável via `API_KEY_HEADER_NAME`), ou
- `Authorization: Bearer <chave>` (configurável via `API_KEY_ACCEPT_BEARER`).

As chaves ficam apenas na configuração do servidor e são comparadas por hash SHA-256 com `MessageDigest.isEqual` (constant-time); nunca são logadas nem devolvidas em respostas. O identificador usado no rate limit é um prefixo do hash da chave (`key:<16 hex>`), não a chave em claro. Requisições sem chave válida recebem `401 Unauthorized` (`application/problem+json`, `WWW-Authenticate: ApiKey realm="b3-radar-api"`).

### Documentação interativa

Com a aplicação em execução:

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

Quando `API_KEY_ENABLED=true`, clique em **Authorize** na Swagger UI e informe a chave em `ApiKeyAuth` (`X-API-Key`). O endpoint `/api/status` permanece público.

### Tratamento de erros e headers de rate limit

Os erros seguem o padrão RFC 9457 (`application/problem+json`):

| Status HTTP | Quando ocorre |
| --- | --- |
| `400` | Parâmetros fora do padrão, tamanho excedido ou limites inválidos (`@Min`, `@Max`, `@Pattern`, `@Size`) |
| `401` | API key ausente ou inválida quando `API_KEY_ENABLED=true` |
| `404` | Cotação, histórico ou ativo não encontrado na brapi |
| `403` | Recurso bloqueado pelo plano atual da brapi (HTTP 403 retornado pela brapi) |
| `429` | Limite de requisições da B3 Radar API excedido **ou** cota/limite de requisições da brapi atingido |
| `502` | Token da brapi ausente/inválido (HTTP 401 da brapi), timeout ou falha de comunicação com a brapi |
| `503` | Backend Redis do rate limit indisponível com `RATE_LIMIT_REDIS_FAIL_OPEN=false` (fail-closed) |
| `500` | Erro inesperado não mapeado |

Quando o rate limit está ativado (`RATE_LIMIT_ENABLED=true`), todas as respostas de `/api/**` (exceto `/api/status`) recebem os headers `X-RateLimit-Limit` e `X-RateLimit-Remaining`. Quando o limite da aplicação é atingido, também é enviado o header `Retry-After` com o tempo de espera em segundos. O limite é contado por hash da API key válida (compartilhado entre IPs/replicas) ou por IP quando não há autenticação ativa/chave válida.

## 5. Como executar

### Pré-requisitos

- **JDK 21 ou superior** instalado e configurado no `PATH` (`java -version`).
- Acesso à internet para consultar `https://brapi.dev` (e para baixar as dependências do Maven na primeira execução).
- Não é necessário instalar o Maven globalmente: o projeto inclui o **Maven Wrapper**.

### Passo 1 — Configurar o token da brapi (recomendado)

Obtenha uma chave gratuita em [brapi.dev](https://brapi.dev/) e configure a variável `BRAPI_TOKEN` no seu terminal.

**Windows (PowerShell):**

```powershell
$env:BRAPI_TOKEN="seu_token_da_brapi"
```

**Windows (Prompt de Comando / CMD):**

```cmd
set BRAPI_TOKEN=seu_token_da_brapi
```

**Linux / macOS:**

```bash
export BRAPI_TOKEN="seu_token_da_brapi"
```

> O arquivo `.env.example` serve apenas como referência dos nomes das variáveis. O Spring Boot **não lê arquivos `.env` automaticamente**; exporte as variáveis no terminal, configure na IDE ou use um gerenciador de ambiente (ex.: `direnv`). Arquivos `.env` reais estão bloqueados no `.gitignore`.

### Passo 2 — Subir a aplicação

Na raiz do projeto:

**Windows:**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux / macOS:**

```bash
./mvnw spring-boot:run
```

A aplicação ficará disponível em `http://localhost:8080`.

### Passo 3 — Executar via JAR (opcional)

Para gerar o pacote executável e rodá-lo diretamente:

```powershell
# Windows (PowerShell)
.\mvnw.cmd clean package
java -jar target/b3-radar-api-0.0.1-SNAPSHOT.jar
```

```bash
# Linux / macOS
./mvnw clean package
java -jar target/b3-radar-api-0.0.1-SNAPSHOT.jar
```

Para rodar em outra porta sem alterar código, defina `SERVER_PORT` (por exemplo, `SERVER_PORT=8081`) ou passe `--server.port=8081` como argumento ao JAR.

## 6. Variáveis de ambiente

Todas as configurações possuem valores padrão e podem ser sobrescritas por variáveis de ambiente (ou pelas propriedades equivalentes do `application.properties`).

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `BRAPI_TOKEN` | *(vazio)* | Token enviado como `Authorization: Bearer <token>` à brapi. Obrigatório para a maioria dos tickers e recursos `/api/v2/stocks/*` |
| `BRAPI_BASE_URL` | `https://brapi.dev` | URL base da brapi (útil também para apontar para mocks em testes manuais) |
| `BRAPI_CONNECT_TIMEOUT` | `3s` | Timeout máximo de conexão com a brapi |
| `BRAPI_READ_TIMEOUT` | `5s` | Timeout máximo de leitura da resposta da brapi |
| `CACHE_COTACOES_TTL` | `2m` | TTL do cache de cotações individuais e em lote |
| `CACHE_HISTORICO_TTL` | `30m` | TTL do cache de histórico de preços |
| `CACHE_DIVIDENDOS_TTL` | `6h` | TTL do cache de dividendos |
| `CACHE_ATIVOS_TTL` | `15m` | TTL do cache de listagem/busca de ativos |
| `CACHE_SETORES_TTL` | `12h` | TTL do cache de setores |
| `CACHE_TICKERS_TTL` | `2m` | TTL do cache da listagem completa de tickers com cotações (`/api/tickers`) |
| `CACHE_MAX_SIZE` | `500` | Máximo de entradas por cache Caffeine |
| `API_KEY_ENABLED` | `false` | Exige API key em `/api/**` (exceto `/api/status` e `OPTIONS`); ative em produção |
| `API_KEYS` | *(vazio)* | Chaves válidas separadas por vírgula; use valores longos e aleatórios (ex.: `openssl rand -hex 32`) |
| `API_KEY_HEADER_NAME` | `X-API-Key` | Nome do header usado para enviar a chave |
| `API_KEY_ACCEPT_BEARER` | `true` | Também aceita `Authorization: Bearer <chave>` |
| `RATE_LIMIT_ENABLED` | `true` | Liga/desliga o rate limit |
| `RATE_LIMIT_BACKEND` | `local` | `local` (Caffeine por instância) ou `redis` (contadores distribuídos) |
| `RATE_LIMIT_MAX_REQUESTS` | `60` | Número máximo de requisições permitidas dentro da janela por chave válida ou IP |
| `RATE_LIMIT_WINDOW` | `1m` | Duração da janela de contagem do rate limit |
| `RATE_LIMIT_TRUST_PROXY_HEADERS` | `false` | Se `true`, usa o primeiro IP de `X-Forwarded-For`; só ative atrás de proxy confiável que sobrescreva esse header |
| `RATE_LIMIT_REDIS_KEY_PREFIX` | `b3-radar:rate-limit:` | Prefixo das chaves de contagem no Redis |
| `RATE_LIMIT_REDIS_FAIL_OPEN` | `false` | `false` = fail-closed (`503` se o Redis cair); `true` = permite requisições sem contador |
| `REDIS_HOST` / `REDIS_PORT` | `localhost` / `6379` | Endereço do Redis quando `RATE_LIMIT_BACKEND=redis` |
| `REDIS_PASSWORD` | *(vazio)* | Senha do Redis |
| `REDIS_SSL_ENABLED` | `false` | Habilita conexão TLS com o Redis |
| `SERVER_SSL_ENABLED` | `false` | Habilita HTTPS nativo do Spring Boot (desative se o TLS for terminado no proxy) |
| `SERVER_SSL_KEY_STORE` | *(vazio)* | Caminho do keystore PKCS#12 com o certificado do servidor |
| `SERVER_SSL_KEY_STORE_PASSWORD` | *(vazio)* | Senha do keystore |
| `SERVER_SSL_KEY_STORE_TYPE` | `PKCS12` | Tipo do keystore |
| `SERVER_SSL_KEY_ALIAS` | *(vazio)* | Alias opcional da chave no keystore |
| `SERVER_HTTP2_ENABLED` | `false` | Habilita HTTP/2 (requer `SERVER_SSL_ENABLED=true`) |
| `TLS_HSTS_ENABLED` | `false` | Emite `Strict-Transport-Security` em conexões seguras (`request.isSecure()`) |
| `TLS_HSTS_MAX_AGE` | `31536000` | Valor de `max-age` do HSTS em `Duration` (ex.: use `365d` ou `31536000s`; sem sufixo, o Spring Boot interpreta números como milissegundos) |
| `SERVER_FORWARD_HEADERS_STRATEGY` | `none` | Use `native` somente atrás de proxy reverso confiável para honrar `X-Forwarded-For`/`X-Forwarded-Proto` |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` | Origens permitidas para requisições de navegador em `/api/**`, separadas por vírgula. Vazio = nenhuma origem externa liberada |
| `SERVER_PORT` | `8080` | Porta HTTP(S) da aplicação |

**Formatos de duração:** valores como `30s` (segundos), `2m` (minutos), `6h` (horas) ou ISO-8601 (`PT2M`).

**CORS:** apenas os métodos `GET` e `OPTIONS` são liberados em `/api/**`, com headers `Accept`, `Content-Type`, `X-API-Key` e `Authorization`.

## 7. Como rodar os testes

Os testes **não precisam de token real nem de conexão com a brapi**: as chamadas externas são simuladas com Mockito ou WireMock.

**Windows (PowerShell):**

```powershell
.\mvnw.cmd test
```

**Linux / macOS:**

```bash
./mvnw test
```

Para rodar uma classe de teste específica:

```powershell
# Windows (PowerShell)
.\mvnw.cmd test "-Dtest=TickerServiceTest"
```

```bash
# Linux / macOS
./mvnw test -Dtest=TickerServiceTest
```

Os relatórios gerados pelo Surefire ficam em `target/surefire-reports/`.

### Estratégia de testes do projeto

- **Unitários de service (JUnit + Mockito):** `CotacaoServiceTest`, `AtivoServiceTest` e `TickerServiceTest` validam mapeamento de DTOs, normalização de tickers, paginação múltipla, deduplicação, ordenação e tratamento de respostas vazias/nulas.
- **Controller (MockMvc com `@WebMvcTest` + `@MockitoBean`):** `CotacaoControllerTest`, `AtivoControllerTest`, `TickerControllerTest` e `StatusControllerTest` cobrem contratos JSON, validação de parâmetros, headers de rate limit e status de erro.
- **Cliente HTTP (WireMock):** `BrapiClientWireMockTest` sobe um servidor HTTP real simulando a brapi para validar URLs, query params, header `Authorization`, desserialização e mapeamento de erros (`401`, `403`, `404`, `429`, `500`).
- **Integração de infraestrutura:** `CacheIntegrationTest` verifica o reuso real do cache Caffeine; `RateLimitFilterTest` testa bloqueio por excesso de requisições, identidade por API key, `X-Forwarded-For` e `503` fail-closed; `RedisRateLimitStoreTest` cobre o contador distribuído (Lua/TTL) e os modos fail-closed/fail-open; `ApiKeyAuthFilterTest`, `SecurityHeadersFilterTest` e `ApiKeyAuthIntegrationTest` cobrem autenticação, CORS e headers de segurança.

## 8. Demonstração

> Os preços, horários e quantidades abaixo são exemplos ilustrativos baseados em respostas reais; os valores mudam conforme o pregão e o universo de ativos da brapi.

### 8.1 Health check

```bash
curl "http://localhost:8080/api/status"
```

```json
{
  "status": "UP",
  "aplicacao": "b3-radar-api",
  "timestamp": "2026-12-28T17:08:24.7939152Z"
}
```

### 8.2 Cotação individual

```bash
# Com API_KEY_ENABLED=false (desenvolvimento local)
curl "http://localhost:8080/api/cotacoes/PETR4"

# Com API_KEY_ENABLED=true (produção)
curl "http://localhost:8080/api/cotacoes/PETR4" -H "X-API-Key: sua_chave_aqui"
```

```json
{
  "ticker": "PETR4",
  "moeda": "BRL",
  "preco": 41.38,
  "variacaoPercentual": 0.83,
  "dataHora": "2026-12-28T17:17:30Z",
  "nome": "PETR4",
  "variacao": 0.34,
  "abertura": 41.04,
  "maximaDia": 41.39,
  "minimaDia": 40.91,
  "fechamentoAnterior": 41.04,
  "volume": 18912800,
  "valorMercado": 562921659459,
  "logoUrl": "https://icons.brapi.dev/icons/PETR4.svg"
}
```

### 8.3 Cotações em lote

```bash
curl "http://localhost:8080/api/cotacoes?symbols=PETR4,VALE3"
```

Retorna um array com objetos no mesmo formato de `CotacaoResponse` para cada ticker encontrado.

### 8.4 Todos os tickers com resumo da cotação

```bash
curl "http://localhost:8080/api/tickers"
```

Exemplo de trecho da resposta (array completo ordenado por `ticker`, tipicamente com ~2.500 itens):

```json
[
  {
    "ticker": "PETR4",
    "nome": "PETROLEO BRASILEIRO S.A. PETROBRAS",
    "preco": 41.31,
    "variacaoPercentual": 0.66,
    "volume": 18822700,
    "valorMercado": 562921659459,
    "moeda": "BRL",
    "tipo": "stock",
    "subtipo": "stock",
    "setor": "Energy Minerals",
    "subsetor": "Petróleo e Gás Integrado",
    "logoUrl": "https://icons.brapi.dev/icons/PETR4.svg"
  }
]
```

No Windows PowerShell, usando `curl.exe` ou `Invoke-RestMethod`:

```powershell
$tickers = Invoke-RestMethod -Uri "http://localhost:8080/api/tickers"
$tickers.Count
$tickers | Where-Object ticker -eq "VALE3"
```

### 8.5 Busca filtrada e paginada de ativos

```bash
curl "http://localhost:8080/api/ativos?search=petr&type=stock&sortBy=volume&sortOrder=desc&limit=10&page=1"
curl "http://localhost:8080/api/ativos/facetas"
```

```json
{
  "ativos": [
    {
      "ticker": "PETR4",
      "nome": "PETROLEO BRASILEIRO S.A. PETROBRAS",
      "preco": 41.34,
      "variacaoPercentual": 0.73,
      "volume": 29086100,
      "valorMercado": 562921659459,
      "setor": "Energy Minerals",
      "subsetor": "Petróleo, Gás e Biocombustíveis",
      "tipo": "stock",
      "subtipo": "stock",
      "logoUrl": "https://icons.brapi.dev/icons/PETR4.svg",
      "isin": "BRPETRACNPR6",
      "nomeLongo": "Petroleo Brasileiro SA Petrobras Preference Shares",
      "moeda": "BRL",
      "bolsa": "B3",
      "ativoAtivo": true,
      "proporcaoBdr": null,
      "tipoBdr": null,
      "classificacaoB3": {
        "setor": "Petróleo, Gás e Biocombustíveis",
        "subsetor": "Petróleo, Gás e Biocombustíveis",
        "segmento": "Exploração, Refino e Distribuição"
      }
    }
  ],
  "paginaAtual": 1,
  "totalPaginas": 1,
  "itensPorPagina": 10,
  "totalItens": 6,
  "temProximaPagina": false
}
```

### 8.6 Histórico de preços e dividendos

```bash
curl "http://localhost:8080/api/cotacoes/ITUB4/historico?range=1mo&interval=1d"
curl "http://localhost:8080/api/cotacoes/ITSA4/dividendos"
```

### 8.7 Exemplo de erro padronizado (`ProblemDetail`)

Requisição com ticker correto no formato, porém inexistente (`400` ocorreria se o formato fosse inválido):

```bash
curl "http://localhost:8080/api/cotacoes/XXXX9"
```

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Cotação não encontrada para: XXXX9"
}
```

## 9. Exposição segura em produção

A aplicação implementa autenticação por API key, HTTPS/TLS nativo (opt-in) e rate limit distribuído via Redis. Para exposição pública, recomenda-se executá-la atrás de um proxy reverso com TLS e contadores compartilhados entre réplicas. A pasta `deploy/` contém um guia completo e artefatos prontos para uso:

- `deploy/README.md` — passo a passo de certificados, segredos, subida da stack, testes e checklist de produção.
- `deploy/nginx.conf` — terminação TLS (1.2/1.3), redirecionamento HTTP→HTTPS, HSTS, headers de segurança, proteção contra bursts no gateway e repasse seguro de `X-Forwarded-For`/`X-Forwarded-Proto`.
- `deploy/docker-compose.yml` — orquestra `nginx` + aplicação + Redis em rede interna, publicando apenas `80`/`443`.
- `Dockerfile` — build multi-stage com JDK 21 e execução como usuário não-root.

Para a documentação via Docker Compose, use `SWAGGER_UI_ENABLED=false` (padrão no `deploy/docker-compose.yml`), que desativa tanto `SPRINGDOC_SWAGGER_UI_ENABLED` quanto `SPRINGDOC_API_DOCS_ENABLED`.

Exemplo mínimo de chamada com a stack de produção:

```bash
curl -i "https://api.seu-dominio.com/api/cotacoes/PETR4" \
  -H "X-API-Key: chave_gerada_com_openssl_rand_hex_32"
```

Sem a chave, a resposta é `401`; ao exceder `RATE_LIMIT_MAX_REQUESTS`, `429` com `Retry-After`; se o Redis cair com `RATE_LIMIT_REDIS_FAIL_OPEN=false`, `503` (fail-closed). Consulte `deploy/README.md` para a configuração detalhada e a alternativa de HTTPS nativo via `SERVER_SSL_*`.

## 10. Limitações conhecidas

1. **Dependência direta da brapi.dev:** a disponibilidade, a latência, a frequência de atualização dos preços e os campos retornados dependem da brapi. A aplicação não possui banco de dados próprio nem fonte alternativa de mercado.
2. **Regras de token e plano da brapi:**
   - Sem `BRAPI_TOKEN`, as consultas individuais/em lote só funcionam para os tickers gratuitos liberados pela brapi (tradicionalmente `PETR4`, `VALE3`, `MGLU3` e `ITUB4`).
   - Os endpoints `/api/v2/stocks/quote`, `/historical` e `/dividends` podem exigir plano compatível na brapi. Quando a brapi retorna `403`, a API repassa `403`; quando retorna `401` (token ausente/inválido), a API converte para `502 Bad Gateway` com a mensagem `"Token da brapi ausente ou inválido"`.
   - `GET /api/tickers`, `GET /api/ativos`, `GET /api/ativos/setores` e `GET /api/ativos/facetas` usam endpoints públicos da brapi e funcionam sem token.
3. **Limite de 10 tickers no lote:** `GET /api/cotacoes?symbols=...` aceita no máximo 10 símbolos por requisição. Para listar o mercado inteiro de uma vez, use `/api/tickers`.
4. **Diferença entre `/api/tickers` e cotação completa:** `/api/tickers` retorna apenas o resumo (`preco`, `variacaoPercentual`, `volume`, `valorMercado`), sem máxima/mínima do dia, preço de abertura, fechamento anterior ou data/hora da cotação. Além disso, **não inclui índices** (`^BVSP`, `IFIX.SA` etc.) nem opções, futuros, criptomoedas, moedas estrangeiras ou Tesouro Direto.
5. **Formato restrito de ticker:** o padrão `[A-Za-z0-9]{4,7}` não aceita símbolos com pontos ou circunflexo (ex.: `^BVSP`, `IFIX.SA`), mesmo que a brapi os possua.
6. **Combinações de `range` e `interval`:** o controller valida cada parâmetro individualmente, mas não valida se a combinação é permitida pela brapi (ex.: `range=10y` com `interval=1m`). Combinações não suportadas pela brapi podem resultar em erro de integração (`502` ou erro informado pela brapi). A ordem dos pontos históricos segue a ordem devolvida pela brapi.
7. **Cache local por instância:** o Caffeine fica em memória na JVM:
   - Não é compartilhado entre múltiplas instâncias/réplicas da aplicação e é perdido a cada reinício.
   - Os dados podem ficar defasados até o fim do TTL configurado (ex.: até 2 minutos para cotações e `/api/tickers`).
   - O cache não usa bloqueio `sync=true`: requisições simultâneas para uma mesma chave expirada podem gerar chamadas paralelas à brapi antes de popular o cache.
8. **Rate limit local por padrão e identidade:**
   - Com `RATE_LIMIT_BACKEND=local` (padrão), os contadores ficam em memória por instância, portanto o limite efetivo multiplica-se se houver várias réplicas sem `RATE_LIMIT_BACKEND=redis`.
   - A janela é fixa (`INCR` + `EXPIRE` no Redis), não deslizante; um pico no início/fim da janela pode liberar até o dobro da cota em um curto intervalo.
   - Requisições que terminam em erro (`400`, `401`, `404`, `502` etc.) também contam na janela.
   - Sem proxy reverso configurado, deixe `RATE_LIMIT_TRUST_PROXY_HEADERS=false`. Se ativar `true` sem um proxy confiável sobrescrevendo `X-Forwarded-For`, clientes maliciosos podem forjar esse header para contornar o limite. Se todos os usuários passarem pelo mesmo proxy e `trust-proxy-headers` estiver `false`, todos compartilharão a mesma cota.
   - Com `RATE_LIMIT_BACKEND=redis` e `RATE_LIMIT_REDIS_FAIL_OPEN=false`, uma indisponibilidade do Redis bloqueia o tráfego com `503` (fail-closed); configure alta disponibilidade para o Redis em produção.
9. **Escopo de domínios:** `/api/ativos` expõe todos os filtros e campos de `/api/v2/tickers`, mas a API não cobre outros produtos da brapi (opções, futuros, fundos, Tesouro Direto, debêntures, câmbio, criptomoedas nem fundamentos avançados de ações/FIIs). Novos domínios dependem de evolução da aplicação.
