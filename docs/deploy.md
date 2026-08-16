# Deploy

O backend vai para o **Fly.io** como container. O frontend é um SPA estático e pode ir para
qualquer CDN (Vercel, Netlify, Cloudflare Pages) ou ser servido pelo próprio Fly.

---

## Backend no Fly.io

### 1. Autenticar

```bash
fly auth login
# ou, em CI, use o token do .env:
export FLY_API_TOKEN="$FLYIO_TOKEN"
```

### 2. Criar o app (uma vez)

```bash
cd backend
fly apps create mariposa-backend
```

Se escolher outro nome, ajuste `app` em `backend/fly.toml`.

### 3. Enviar os segredos

```bash
make secrets
```

Que é o equivalente a:

```bash
fly secrets set \
  MONGODB_CON_STRING="mongodb+srv://..." \
  TOKEN_API_LISTA_CNAE="..."
```

> Os segredos **nunca** entram em `fly.toml` nem no repositório. `fly.toml` só carrega
> configuração não sensível (porta, nome do banco, flags da JVM).

### 4. Publicar

```bash
make deploy      # fly deploy
make logs        # acompanhar
```

### 5. Liberar o CORS para o frontend publicado

```bash
fly secrets set CORS_ORIGINS="https://meu-frontend.exemplo"
```

---

## O que o Fly executa

`backend/Dockerfile` é multi-stage:

1. **build** — `maven:3.9-eclipse-temurin-21`, com o `pom.xml` copiado sozinho antes do código
   para que o Docker cacheie o download das dependências;
2. **runtime** — `eclipse-temurin:21-jre-alpine`, só o JRE, rodando como usuário `mariposa` sem
   privilégios.

```dockerfile
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Djava.security.egd=file:/dev/./urandom"
```

`MaxRAMPercentage` respeita o limite de memória do container (a máquina padrão tem 512 MB), e
`UseSerialGC` é o GC certo para 1 vCPU.

### Health checks

`fly.toml` aponta para `/actuator/health/readiness`. O Spring só reporta `readiness` quando o
contexto terminou de subir e o Mongo respondeu, então o Fly não manda tráfego cedo demais.

### Auto-stop

```toml
auto_stop_machines = "stop"
min_machines_running = 0
```

A máquina hiberna sem tráfego e acorda na primeira requisição. Ótimo para custo, mas o primeiro
acesso paga o cold start (alguns segundos de JVM). Para um ambiente sempre quente, use
`min_machines_running = 1`.

### Sessões MCP e Streamable HTTP — rode com UMA máquina

O endpoint `/mcp` mantém conexões SSE abertas e guarda as sessões **em memória**. O
`Mcp-Session-Id` criado numa máquina não existe na outra, então com duas máquinas o cliente de IA
perde a sessão assim que o balanceador troca de destino.

O primeiro `fly deploy` cria **duas** máquinas por padrão (alta disponibilidade). Escale de volta:

```bash
fly scale count 1 --app mariposa-backend
```

`fly deploy` atualiza as máquinas existentes em vez de criar novas, então isso se mantém entre
deploys — mas confira com `fly status` depois de cada um.

Para rodar de verdade com várias máquinas, troque o servidor para o modo sem estado:

```yaml
spring.ai.mcp.server.protocol: STATELESS
```

---

## Frontend

```bash
cd frontend
npm run build       # gera dist/
```

Publique `dist/` onde preferir. Como o SPA usa rotas do lado do cliente, configure o host para
devolver `index.html` em qualquer caminho.

Em produção não há proxy do Vite, então uma das duas:

- servir frontend e backend sob o mesmo domínio (com um reverse proxy roteando `/api` e `/mcp`); ou
- apontar o frontend para a URL do backend e liberar essa origem em `CORS_ORIGINS`.

Neste segundo caso, troque o `BASE` de `frontend/src/lib/api.ts` por uma variável de ambiente:

```ts
const BASE = `${import.meta.env.VITE_API_URL ?? ''}/api/v1`
```

---

## MongoDB

Qualquer MongoDB 6+ serve; o projeto foi desenvolvido contra o **Atlas**.

- Libere o IP de saída do Fly na allowlist do Atlas (ou use `0.0.0.0/0` em ambiente de teste).
- Índices são criados automaticamente (`spring.data.mongodb.auto-index-creation=true`): único em
  `cnpj` e simples em `razaoSocial`, `status` e `criadoEm`.
- Coleções: `empresas` e `cnaes`.
- Use bancos separados por ambiente (`MONGODB_DATABASE=mariposa_dev` local,
  `mariposa` em produção).

O catálogo de CNAEs é replicado automaticamente no primeiro boot de um banco vazio.

---

## Variáveis de ambiente

| Variável | Obrigatória | Padrão | Descrição |
|---|---|---|---|
| `MONGODB_CON_STRING` | **sim** | — | String de conexão do MongoDB |
| `MONGODB_DATABASE` | não | `mariposa` | Banco dentro do cluster |
| `TOKEN_API_LISTA_CNAE` | não | — | Só para `sincronizar?origem=api` |
| `PORT` | não | `8080` | Porta HTTP |
| `CORS_ORIGINS` | não | `http://localhost:5173,...` | Origens liberadas |
| `CNAE_SEED_ON_STARTUP` | não | `true` | Replica o catálogo no boot |
| `LOG_LEVEL` | não | `INFO` | Nível de log de `br.com.mariposa` |

---

---

## Estado atual do ambiente publicado

| Item | Valor |
|---|---|
| App | `mariposa-backend` |
| URL | https://mariposa-backend.fly.dev |
| Região | `gru` (São Paulo) |
| Máquinas | 1 × `shared-cpu-1x` / 512 MB |
| Imagem | 141 MB |
| Banco | MongoDB Atlas, database `mariposa` |
| Catálogo | 1.359 CNAEs replicados no primeiro boot |
| MCP | 11 ferramentas em `/mcp` (Streamable HTTP, `2025-06-18`) |

**Sem autenticação.** A API e o MCP estão abertos, incluindo as operações de escrita — qualquer
pessoa com a URL pode cadastrar ou apagar empresas. É o primeiro item a resolver antes de divulgar
o endereço.

---

## Checklist antes de publicar

- [ ] `make check` passa (46 testes + typecheck)
- [ ] `.env` **não** está versionado (`git check-ignore .env` deve responder `.env`)
- [ ] Segredos enviados por `fly secrets`, não em `fly.toml`
- [ ] `CORS_ORIGINS` aponta para o domínio real do frontend
- [ ] IP do Fly liberado na allowlist do Atlas
- [ ] `/actuator/health` responde `UP` depois do deploy
- [ ] `make mcp-tools` lista as 11 ferramentas contra a URL de produção
