# B3 Radar API

API REST desenvolvida em **Java 21** e **Spring Boot 4** para consulta de cotações, listagem de tickers, histórico de preços, dividendos e busca de ativos da **B3**, consumindo dados da [brapi.dev](https://brapi.dev/).

## 1. O que é

A **B3 Radar API** é uma camada intermediária (*backend for frontend*) entre aplicações clientes — como frontends web, apps mobile, scripts e automações — e a API da **brapi.dev**.

Em vez de cada cliente chamar a brapi diretamente e precisar conhecer o token de acesso, os detalhes de paginação e os formatos de resposta externos, a aplicação centraliza essas chamadas e entrega um contrato REST próprio, em português, com DTOs imutáveis (`record`), cache em memória, controle de requisições por IP e documentação interativa via Swagger/OpenAPI.

O token da brapi fica somente no servidor e só é enviado à brapi quando configurado.

## 2. Objetivo

- **Proteger credenciais:** esconder o token da brapi do cliente final, evitando vazamento em código frontend ou aplicativos mobile.
- **Simplificar o consumo:** oferecer rotas previsíveis (`/api/...`) com respostas padronizadas e nomes de campos em português.
- **Reduzir custo e latência:** reutilizar respostas por meio de cache Caffeine com TTL específico por domínio, economizando a cota do plano da brapi.
- **Proteger a aplicação:** aplicar rate limit por IP, CORS restritivo, validação de parâmetros e tratamento padronizado de erros (`ProblemDetail`).
- **Facilitar a descoberta de ativos:** permitir tanto a listagem completa de tickers com cotação (`/api/tickers`) quanto busca paginada com filtros (`/api/ativos`).

## 3. Tecnologias

| Categoria | Tecnologia |
| --- | --- |
| Linguagem | Java 21 |
| Framework principal | Spring Boot 4.1.4 (Spring MVC / Web MVC) |
| Cliente HTTP | Spring `RestClient` sobre JDK `HttpClient` (timeouts configuráveis) |
| Cache | Spring Cache + Caffeine (em memória) |
| Validação | Jakarta Bean Validation (Hibernate Validator) |
| Documentação | SpringDoc OpenAPI 3.0.0 (Swagger UI e OpenAPI JSON) |
| Build | Maven (via Maven Wrapper `mvnw` / `mvnw.cmd`, sem exigir Maven instalado) |
| Serialização | Jackson (`record`s Java, `BigDecimal` e `Instant` ISO-8601) |
| Utilitários | Spring Boot DevTools (ambiente de desenvolvimento) |
| Testes | JUnit, Mockito, AssertJ, MockMvc (`@WebMvcTest`) e WireMock 3.13.3 |

## 4. Funcionalidades e Endpoints

Todos os endpoints são públicos na aplicação (não há login próprio) e usam o método `GET`.

| Método | Rota | Descrição |
| --- | --- | --- |
| `GET` | `/api/tickers` | Lista todos os tickers da B3 (ações, FIIs, ETFs, BDRs e units) com resumo da cotação, ordenados alfabeticamente e sem paginação |
| `GET` | `/api/cotacoes/{ticker}` | Cotação completa e atualizada (ou último fechamento) de um ativo |
| `GET` | `/api/cotacoes?symbols=PETR4,VALE3` | Cotações em lote para até 10 tickers separados por vírgula |
| `GET` | `/api/cotacoes/{ticker}/historico?range=1mo&interval=1d` | Série histórica de preços (OHLCV) com fechamento ajustado |
| `GET` | `/api/cotacoes/{ticker}/dividendos` | Histórico de proventos em dinheiro (dividendos e JCP) |
| `GET` | `/api/ativos?search=&type=&sector=&sortBy=volume&limit=20&page=1` | Busca paginada de ativos com filtro por texto, tipo e setor, e ordenação |
| `GET` | `/api/ativos/setores` | Lista de setores disponíveis para uso no filtro `sector` |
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
- `search` (opcional, até 50 caracteres): texto parcial de ticker ou nome da empresa.
- `type` (opcional): `stock`, `fund` ou `bdr`.
- `sector` (opcional, até 80 caracteres): nome do setor conforme retornado por `/api/ativos/setores`.
- `sortBy` (padrão `volume`): `name`, `close`, `change`, `change_abs`, `volume` ou `market_cap_basic`.
- `limit` (padrão `20`, mínimo `1`, máximo `100`) e `page` (padrão `1`, mínimo `1`).
- Retorna um objeto paginado com `ativos`, `paginaAtual`, `totalPaginas`, `itensPorPagina`, `totalItens` e `temProximaPagina`.

### Documentação interativa

Com a aplicação em execução:

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

### Tratamento de erros e headers de rate limit

Os erros seguem o padrão RFC 9457 (`application/problem+json`):

| Status HTTP | Quando ocorre |
| --- | --- |
| `400` | Parâmetros fora do padrão, tamanho excedido ou limites inválidos (`@Min`, `@Max`, `@Pattern`, `@Size`) |
| `404` | Cotação, histórico ou ativo não encontrado na brapi |
| `403` | Recurso bloqueado pelo plano atual da brapi (HTTP 403 retornado pela brapi) |
| `429` | Limite de requisições por IP da B3 Radar API excedido **ou** cota/limite de requisições da brapi atingido |
| `502` | Token da brapi ausente/inválido (HTTP 401 da brapi), timeout ou falha de comunicação com a brapi |
| `500` | Erro inesperado não mapeado |

Quando o rate limit está ativado (`RATE_LIMIT_ENABLED=true`), todas as respostas de `/api/**` (exceto `/api/status`) recebem os headers `X-RateLimit-Limit` e `X-RateLimit-Remaining`. Quando o limite da aplicação é atingido, também é enviado o header `Retry-After` com o tempo de espera em segundos.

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
| `RATE_LIMIT_ENABLED` | `true` | Liga/desliga o rate limit por IP |
| `RATE_LIMIT_MAX_REQUESTS` | `60` | Número máximo de requisições permitidas por IP dentro da janela |
| `RATE_LIMIT_WINDOW` | `1m` | Duração da janela de contagem do rate limit |
| `RATE_LIMIT_TRUST_PROXY_HEADERS` | `false` | Se `true`, usa o primeiro IP de `X-Forwarded-For` como identificador do cliente |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` | Origens permitidas para requisições de navegador em `/api/**`, separadas por vírgula. Vazio = nenhuma origem externa liberada |
| `SERVER_PORT` | `8080` | Porta HTTP da aplicação |

**Formatos de duração:** valores como `30s` (segundos), `2m` (minutos), `6h` (horas) ou ISO-8601 (`PT2M`).

**CORS:** apenas os métodos `GET` e `OPTIONS` são liberados em `/api/**`, com headers `Accept` e `Content-Type`.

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
- **Integração de infraestrutura:** `CacheIntegrationTest` verifica o reuso real do cache Caffeine e `RateLimitFilterTest` testa o bloqueio por excesso de requisições e o tratamento de `X-Forwarded-For`.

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
curl "http://localhost:8080/api/cotacoes/PETR4"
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
curl "http://localhost:8080/api/ativos?search=petr&type=stock&sortBy=volume&limit=10&page=1"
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
      "subsetor": "Petróleo e Gás Integrado",
      "tipo": "stock",
      "subtipo": "stock",
      "logoUrl": "https://icons.brapi.dev/icons/PETR4.svg"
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

## 9. Limitações conhecidas

1. **Dependência direta da brapi.dev:** a disponibilidade, a latência, a frequência de atualização dos preços e os campos retornados dependem da brapi. A aplicação não possui banco de dados próprio nem fonte alternativa de mercado.
2. **Regras de token e plano da brapi:**
   - Sem `BRAPI_TOKEN`, as consultas individuais/em lote só funcionam para os tickers gratuitos liberados pela brapi (tradicionalmente `PETR4`, `VALE3`, `MGLU3` e `ITUB4`).
   - Os endpoints `/api/v2/stocks/quote`, `/historical` e `/dividends` podem exigir plano compatível na brapi. Quando a brapi retorna `403`, a API repassa `403`; quando retorna `401` (token ausente/inválido), a API converte para `502 Bad Gateway` com a mensagem `"Token da brapi ausente ou inválido"`.
   - `GET /api/tickers`, `GET /api/ativos` e `GET /api/ativos/setores` usam endpoints públicos da brapi e funcionam sem token.
3. **Limite de 10 tickers no lote:** `GET /api/cotacoes?symbols=...` aceita no máximo 10 símbolos por requisição. Para listar o mercado inteiro de uma vez, use `/api/tickers`.
4. **Diferença entre `/api/tickers` e cotação completa:** `/api/tickers` retorna apenas o resumo (`preco`, `variacaoPercentual`, `volume`, `valorMercado`), sem máxima/mínima do dia, preço de abertura, fechamento anterior ou data/hora da cotação. Além disso, **não inclui índices** (`^BVSP`, `IFIX.SA` etc.) nem opções, futuros, criptomoedas, moedas estrangeiras ou Tesouro Direto.
5. **Formato restrito de ticker:** o padrão `[A-Za-z0-9]{4,7}` não aceita símbolos com pontos ou circunflexo (ex.: `^BVSP`, `IFIX.SA`), mesmo que a brapi os possua.
6. **Combinações de `range` e `interval`:** o controller valida cada parâmetro individualmente, mas não valida se a combinação é permitida pela brapi (ex.: `range=10y` com `interval=1m`). Combinações não suportadas pela brapi podem resultar em erro de integração (`502` ou erro informado pela brapi). A ordem dos pontos históricos segue a ordem devolvida pela brapi.
7. **Cache local por instância:** o Caffeine fica em memória na JVM:
   - Não é compartilhado entre múltiplas instâncias/réplicas da aplicação e é perdido a cada reinício.
   - Os dados podem ficar defasados até o fim do TTL configurado (ex.: até 2 minutos para cotações e `/api/tickers`).
   - O cache não usa bloqueio `sync=true`: requisições simultâneas para uma mesma chave expirada podem gerar chamadas paralelas à brapi antes de popular o cache.
8. **Rate limit local e por IP:**
   - Os contadores também são em memória por instância, portanto o limite efetivo multiplica-se se houver várias réplicas atrás de um balanceador sem afinidade de sessão.
   - Requisições que terminam em erro (`400`, `404`, `502` etc.) também contam na janela.
   - Sem proxy reverso configurado, deixe `RATE_LIMIT_TRUST_PROXY_HEADERS=false`. Se ativar `true` sem um proxy confiável removendo/sobrescrevendo `X-Forwarded-For`, clientes maliciosos podem forjar esse header para contornar o limite. Se todos os usuários passarem pelo mesmo proxy e `trust-proxy-headers` estiver `false`, todos compartilharão a mesma cota.
9. **Sem autenticação própria e sem HTTPS nativo configurado:** CORS restringe chamadas originadas por navegadores, mas não impede chamadas diretas via `curl`, Postman ou servidores. Para exposição pública em produção, recomenda-se colocar a API atrás de um gateway/proxy reverso com HTTPS, autenticação e políticas de rate limit distribuído.
10. **Escopo de filtros e campos:** nem todos os parâmetros suportados pela brapi estão expostos (por exemplo, `/api/ativos` não expõe filtros `subType`, `subsector`, `sortOrder`, `bdrType` ou `isin`). Novos tipos de ativos e fundamentos avançados dependem de evolução da aplicação.
