# B3 Radar API

API REST em Java 21 e Spring Boot para consultar cotações, histórico, dividendos e ativos negociados na B3. O projeto usa a [brapi.dev](https://brapi.dev/) como fonte de dados e entrega um contrato próprio da aplicação.

## Por que este projeto existe

Consumir a brapi diretamente em cada cliente expõe credenciais e repete a lógica de integração. Esta API centraliza esse acesso e oferece:

- contratos REST consistentes e tipados;
- cache em memória para reduzir chamadas externas;
- autenticação opcional por API key;
- rate limiting local ou distribuído com Redis;
- validação, tratamento padronizado de erros e OpenAPI/Swagger;
- configuração para execução local, Docker e HTTPS.

## Principais recursos

- cotação individual e consulta em lote;
- histórico de preços e dividendos;
- listagem completa e busca paginada de ativos;
- filtros por setor, subsetor, tipo e subtipo;
- cache Caffeine com TTL configurável;
- API key com hash SHA-256;
- rate limit por usuário autenticado ou IP;
- documentação interativa com Swagger;
- deploy com Docker, nginx, HTTPS e Redis.

## Tecnologias

| Área | Tecnologia |
| --- | --- |
| Linguagem | Java 21 |
| Framework | Spring Boot 4, Spring MVC, Spring Validation |
| Integração HTTP | RestClient / JDK HttpClient |
| Cache | Caffeine + Spring Cache |
| Segurança | API key, HTTPS/TLS, CORS e security headers |
| Rate limit | Caffeine ou Redis com Lua |
| Documentação | SpringDoc OpenAPI 3 |
| Build | Maven Wrapper |
| Testes | JUnit, Mockito, AssertJ, MockMvc e WireMock |
| Deploy | Docker Compose, nginx e Redis |

## Endpoints

| Método | Rota | Uso |
| --- | --- | --- |
| `GET` | `/api/status` | Health check público |
| `GET` | `/api/cotacoes/{ticker}` | Cotação de um ativo |
| `GET` | `/api/cotacoes?symbols=PETR4,VALE3` | Cotações em lote, até 10 símbolos |
| `GET` | `/api/cotacoes/{ticker}/historico` | Histórico por período e intervalo |
| `GET` | `/api/cotacoes/{ticker}/dividendos` | Dividendos e JCP |
| `GET` | `/api/tickers` | Tickers da B3 com resumo de cotação |
| `GET` | `/api/ativos` | Busca paginada e filtrada de ativos |
| `GET` | `/api/ativos/setores` | Setores disponíveis |
| `GET` | `/api/ativos/facetas` | Facetas disponíveis para filtros |

A documentação completa dos parâmetros está disponível no Swagger:

- `http://localhost:8080/swagger-ui.html`
- `http://localhost:8080/v3/api-docs`

## Execução rápida

### Pré-requisitos

- JDK 21;
- acesso à internet na primeira execução;
- Maven não é necessário, pois o projeto inclui o Maven Wrapper.

### Windows

```powershell
# Opcional: aumenta o conjunto de ativos disponíveis
$env:BRAPI_TOKEN="seu_token_da_brapi"

.\mvnw.cmd spring-boot:run
```

### Linux/macOS

```bash
export BRAPI_TOKEN="seu_token_da_brapi"
./mvnw spring-boot:run
```

Sem `BRAPI_TOKEN`, alguns tickers públicos podem continuar disponíveis. Os endpoints que usam cotações detalhadas ou dados históricos podem exigir um plano compatível na brapi.

A aplicação inicia em `http://localhost:8080`.

```bash
curl http://localhost:8080/api/status
curl http://localhost:8080/api/cotacoes/PETR4
curl "http://localhost:8080/api/ativos?search=petr&type=stock&sortBy=volume&limit=10&page=1"
```

### Executar o JAR

```bash
./mvnw clean package
java -jar target/b3-radar-api-0.0.1-SNAPSHOT.jar
```

No Windows, use `.\mvnw.cmd` e o mesmo comando `java -jar`.

## Testes

Os testes não dependem de credenciais ou de uma instância real da brapi.

```bash
./mvnw test
```

No Windows:

```powershell
.\mvnw.cmd test
```

Cobertura principal:

- services: regras de negócio, normalização e paginação;
- controllers: contrato JSON, validação e status HTTP;
- cliente HTTP: integração simulada com WireMock;
- segurança e cache: API key, headers, Caffeine e Redis;
- testes de integração: autenticação e infraestrutura.

Os relatórios são gerados em `target/surefire-reports/`.

## Configuração

Os valores padrão estão em `src/main/resources/application.properties`. As principais variáveis são:

| Variável | Padrão | Finalidade |
| --- | --- | --- |
| `BRAPI_TOKEN` | vazio | Credencial da brapi |
| `BRAPI_BASE_URL` | `https://brapi.dev` | URL da integração |
| `API_KEY_ENABLED` | `false` | Exige API key em `/api/**` |
| `API_KEYS` | vazio | Chaves válidas separadas por vírgula |
| `RATE_LIMIT_ENABLED` | `true` | Ativa o controle de requisições |
| `RATE_LIMIT_BACKEND` | `local` | `local` ou `redis` |
| `RATE_LIMIT_MAX_REQUESTS` | `60` | Requisições por janela |
| `RATE_LIMIT_WINDOW` | `1m` | Duração da janela |
| `CORS_ALLOWED_ORIGINS` | URLs locais | Origens autorizadas no navegador |
| `SERVER_PORT` | `8080` | Porta da aplicação |

O arquivo `.env.example` lista todas as configurações disponíveis. Não coloque o token real em `application.properties`; exporte as variáveis no sistema ou configure-as na IDE.

Exemplo de autenticação:

```bash
curl http://localhost:8080/api/cotacoes/PETR4 \
  -H "X-API-Key: sua_chave"
```

## Docker e produção

Para publicar com HTTPS, API key e rate limit distribuído:

```bash
docker compose -f deploy/docker-compose.yml up --build -d
```

A stack disponibiliza nginx em `80/443`, aplica HTTPS e mantém API e Redis em uma rede interna. Consulte [`deploy/README.md`](deploy/README.md) para certificados, segredos, testes e checklist de produção.

O `Dockerfile` usa build multi-stage com JDK 21, gera uma imagem enxuta com JRE 21 e executa como usuário não-root.

## Qualidade técnica

- arquitetura em camadas: controllers, services, clients e DTOs;
- DTOs Java `record` para respostas explícitas e imutáveis;
- validação na entrada e erros no formato RFC 9457 (`ProblemDetail`);
- integração externa isolada por cliente dedicado;
- cache separado por domínio;
- proteção contra abuso com API key e rate limiting;
- testes unitários e de integração com dependências externas simuladas.

## Limitações conhecidas

- a disponibilidade e a atualização dos dados dependem da brapi.dev;
- recursos avançados podem depender do plano da conta na brapi;
- o cache Caffeine é local a cada réplica da aplicação;
- sem Redis, o rate limit também é local a cada réplica;
- `/api/cotacoes` aceita no máximo 10 símbolos por requisição;
- a API cobre os mercados expostos pelos endpoints utilizados da brapi e não possui banco próprio.

## Estrutura do projeto

```text
src/main/java/com/example/b3_radar_api/
├── client/       integração HTTP com a brapi
├── config/       segurança, cache, Redis e configuração
├── controller/   endpoints REST
├── dto/          contratos de resposta
├── exception/    tratamento padronizado de erros
└── service/      regras de negócio e orquestração
```
