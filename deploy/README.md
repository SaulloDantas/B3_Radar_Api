# Guia de exposição segura (proxy reverso + HTTPS + API key + Redis)

Este guia mostra como colocar a B3 Radar API atrás de um proxy reverso com **HTTPS**, **autenticação por API key** e **rate limit distribuído via Redis**, usando os artefatos desta pasta:

| Arquivo | Função |
| --- | --- |
| `nginx.conf` | Termina TLS, redireciona HTTP → HTTPS, adiciona headers de segurança, repassa `X-Forwarded-*` e aplica proteção de borda contra bursts |
| `docker-compose.yml` | Sobe `nginx` + `api` + `redis` em uma rede interna (somente as portas 80/443 são publicadas) |
| `../Dockerfile` | Build multi-stage da aplicação, execução como usuário não-root |

A aplicação continua sendo a fonte de verdade para:
- **Autenticação:** `X-API-Key` ou `Authorization: Bearer <key>` em `/api/**` (`/api/status` e `OPTIONS` públicos).
- **Rate limit distribuído:** contadores atômicos no Redis por hash da chave válida (ou por IP quando não autenticado), compartilhados entre réplicas.
- **Headers de resposta:** `X-RateLimit-Limit`, `X-RateLimit-Remaining`, `Retry-After` e `Strict-Transport-Security` (quando `TLS_HSTS_ENABLED=true` e a requisição é HTTPS).

## 1. Gerar segredos

```bash
# Chaves de acesso (uma ou mais, separadas por vírgula em API_KEYS)
openssl rand -hex 32
openssl rand -hex 32

# Senha do Redis
openssl rand -hex 24
```

Copie `.env.example` para `.env` na raiz do projeto e preencha:

```dotenv
BRAPI_TOKEN=seu_token_da_brapi
API_KEYS=chave_aleatoria_1,chave_aleatoria_2
REDIS_PASSWORD=senha_aleatoria_do_redis
CORS_ALLOWED_ORIGINS=https://seu-frontend.example.com
RATE_LIMIT_MAX_REQUESTS=60
RATE_LIMIT_WINDOW=1m
RATE_LIMIT_REDIS_FAIL_OPEN=false
SWAGGER_UI_ENABLED=false
```

> Nunca commite `.env`, chaves privadas nem certificados. O `.gitignore` já bloqueia esses arquivos.

## 2. Certificado TLS

**Produção (Let's Encrypt com certbot):** gere `deploy/certs/fullchain.pem` e `deploy/certs/privkey.pem` usando `certbot certonly --webroot -w deploy/certbot-www -d api.seu-dominio.com` e configure a renovação automática (recarregue o nginx depois).

**Teste local (self-signed):**

```bash
mkdir -p deploy/certs deploy/certbot-www
openssl req -x509 -newkey rsa:2048 -nodes -days 30 \
  -keyout deploy/certs/privkey.pem -out deploy/certs/fullchain.pem \
  -subj "/CN=localhost"
```

## 3. Subir a stack

Na raiz do projeto:

```bash
docker compose -f deploy/docker-compose.yml up --build -d
docker compose -f deploy/docker-compose.yml ps
```

O nginx escuta em `http://localhost:80` (redireciona para HTTPS) e `https://localhost:443`. A porta `8080` da aplicação **não** é publicada; o único caminho de entrada é o proxy.

## 4. Testar

```bash
# Health check público (sem API key e sem rate limit)
curl -k https://localhost/api/status

# Sem chave -> 401
curl -i -k https://localhost/api/cotacoes/PETR4

# Com chave -> 200
curl -i -k https://localhost/api/cotacoes/PETR4 \
  -H 'X-API-Key: chave_aleatoria_1'

# Também aceito via Bearer
curl -i -k https://localhost/api/cotacoes/PETR4 \
  -H 'Authorization: Bearer chave_aleatoria_1'
```

Respostas esperadas:

| Status | Significado |
| --- | --- |
| `401` | API key ausente ou inválida (`WWW-Authenticate: ApiKey`) |
| `429` | Limite excedido; observe o header `Retry-After` |
| `503` | Redis indisponível com `RATE_LIMIT_REDIS_FAIL_OPEN=false` (fail-closed, evita liberar tráfego sem controle) |

Para confirmar o rate limit distribuído, escale a aplicação (`docker compose -f deploy/docker-compose.yml up -d --scale api=2`) e faça requisições acima de `RATE_LIMIT_MAX_REQUESTS`: o contador continua compartilhado porque ambos os containers apontam para o mesmo Redis.

## 5. HTTPS nativo no Spring Boot (alternativa sem proxy)

Se desejar terminar TLS diretamente na JVM, gere um keystore PKCS#12 e configure:

```dotenv
SERVER_SSL_ENABLED=true
SERVER_SSL_KEY_STORE=/caminho/para/keystore.p12
SERVER_SSL_KEY_STORE_PASSWORD=senha_do_keystore
SERVER_HTTP2_ENABLED=true
TLS_HSTS_ENABLED=true
SERVER_FORWARD_HEADERS_STRATEGY=none
RATE_LIMIT_TRUST_PROXY_HEADERS=false
```

Nesse modo o HSTS só é emitido quando `request.isSecure()` é `true`. Quando o TLS é terminado no proxy, mantenha `SERVER_SSL_ENABLED=false`, `SERVER_FORWARD_HEADERS_STRATEGY=native`, `RATE_LIMIT_TRUST_PROXY_HEADERS=true` e `TLS_HSTS_ENABLED=true`.

## 6. Checklist de produção

- [ ] `API_KEY_ENABLED=true` com chaves longas e aleatórias (`openssl rand -hex 32`); rotacione removendo a chave antiga de `API_KEYS`.
- [ ] `RATE_LIMIT_BACKEND=redis` e Redis protegido por senha/rede privada; `RATE_LIMIT_REDIS_FAIL_OPEN=false`.
- [ ] `RATE_LIMIT_TRUST_PROXY_HEADERS=true` **somente** se o proxy sobrescrever `X-Forwarded-For` (no `nginx.conf`, `proxy_set_header X-Forwarded-For $remote_addr` descarta qualquer valor forjado pelo cliente; se houver CDN na frente, configure `set_real_ip_from` com os CIDRs confiáveis para que `$remote_addr` seja o IP real).
- [ ] `CORS_ALLOWED_ORIGINS` restrito às origens reais do frontend.
- [ ] `SWAGGER_UI_ENABLED=false` no Docker Compose (ou `SPRINGDOC_SWAGGER_UI_ENABLED=false` / `SPRINGDOC_API_DOCS_ENABLED=false` em execução direta) se a documentação não deva ser pública.
- [ ] Porta `8080` e Redis **não** expostos publicamente.
- [ ] Certificado válido, renovação automática e `Strict-Transport-Security` ativo.
