# Mariposa

Plataforma de cadastro de empresas brasileiras com **duas portas de entrada sobre o mesmo núcleo**:
uma API REST para o frontend e um **servidor MCP (Streamable HTTP)** para clientes de IA.

Digite um CNPJ e o formulário se preenche sozinho a partir da Receita Federal. Ou peça a mesma
coisa conversando com uma IA — as duas rotas executam exatamente o mesmo código de negócio.

```
┌─────────────┐   /api/v1    ┌──────────────────────────────┐
│  React SPA  │─────────────▶│                              │
└─────────────┘              │   Núcleo (Java puro)         │      ┌──────────┐
                             │   domínio + casos de uso     │─────▶│ MongoDB  │
┌─────────────┐   /mcp       │                              │      └──────────┘
│ Cliente IA  │─────────────▶│                              │─────▶ Open CNPJ
└─────────────┘              └──────────────────────────────┘─────▶ Lista CNAE
```

---

> **Quer implementar isto em outra linguagem?** A pasta [`base/`](base/) traz a arquitetura, os
> contratos (OpenAPI + JSON Schema) e uma suíte de conformidade com 57 verificações que roda contra
> qualquer implementação. As duas referências em Java passam 57/57.

## Sumário

- [Como rodar](#como-rodar)
- [Arquitetura](#arquitetura)
- [O modelo de domínio](#o-modelo-de-domínio)
- [Decisões e o porquê de cada uma](#decisões-e-o-porquê-de-cada-uma)
- [Backend](#backend)
- [Frontend](#frontend)
- [MCP](#mcp)
- [Testes](#testes)
- [Deploy](#deploy)
- [Como evoluir o sistema](#como-evoluir-o-sistema)

**Documentos detalhados:** [arquitetura](docs/arquitetura.md) ·
[por que Spring](docs/por-que-spring.md) · [Quarkus vs Spring](docs/quarkus-vs-spring.md) · [API REST](docs/api.md) · [MCP](docs/mcp.md) ·
[métricas](docs/metricas.md) · [métricas Spring](docs/analise-metricas-2026-08-16.md) ·
[métricas Quarkus](docs/analise-metricas-quarkus-2026-08-16.md) ·
[deploy](docs/deploy.md)

---

## Como rodar

**Pré-requisitos:** Java 21+, Maven 3.9+, Node 20+, uma string de conexão MongoDB.

```bash
make env      # cria o .env a partir do .env.example
# preencha MONGODB_CON_STRING no .env

make setup    # instala dependências do backend e do frontend
make dev      # sobe os dois: backend em :8080, frontend em :5173
```

| URL | O que é |
|---|---|
| http://localhost:5173 | Interface web |
| http://localhost:8080/api/v1 | API REST |
| http://localhost:8080/mcp | Servidor MCP (Streamable HTTP) |
| http://localhost:8080/swagger-ui.html | Documentação interativa da API |
| http://localhost:8080/actuator/health | Health check |

Se alguma porta já estiver em uso:

```bash
make dev BACKEND_PORT=8099 FRONTEND_PORT=5174
```

No primeiro boot, o backend replica **1.359 CNAEs** do snapshot local
(`backend/src/main/resources/data/cnaes.json`) para o MongoDB. É automático e idempotente:
se a coleção já tiver dados, ele não faz nada.

Rode `make help` para ver todos os alvos.

### Recarregando ao editar

`make dev` já sobe o backend com **Spring Boot DevTools** e um recompilador que observa
`backend/src`. Salvou um `.java`, a aplicação volta sozinha em ~2s.

É importante ser preciso no nome: **isso é reinício rápido, não hot reload de verdade.** O
DevTools usa dois classloaders — um guarda as dependências (que não mudam) e outro só as suas
classes. Reiniciar descarta apenas o segundo, então o boot cai de ~4,5s para ~2,5s. Mas é um
reinício: **todo estado em memória se perde.**

O detalhe que costuma pegar as pessoas: **o DevTools observa `target/classes`, não `src/`.** Ele
reage a classes recompiladas. Numa IDE com build automático, ela recompila e o DevTools reinicia.
Rodando `mvn spring-boot:run` no terminal, nada recompila sozinho — por isso o alvo `watch` existe:

```bash
make watch    # loop que roda `mvn compile` quando algo em src/ muda (já incluso no make dev)
```

Se você usa IntelliJ ou VS Code com build automático, o `watch` é redundante — rode `make back`
em vez de `make dev` e deixe a IDE compilar.

| Muda o quê | O que acontece |
|---|---|
| Corpo de método, novo endpoint, nova classe | Reinício automático, ~2s |
| `application.yml` | Reinício automático |
| `pom.xml` (dependência nova) | **Reinício manual** — as jars vivem no classloader base |
| `resources/data/cnaes.json` | Ignorado de propósito (`additional-exclude`) |
| Qualquer coisa no frontend | HMR do Vite: instantâneo e **preserva o estado** da tela |

Duas consequências práticas do reinício:

- **as sessões MCP morrem.** Elas vivem em memória, então um cliente de IA conectado precisa
  refazer o handshake depois de cada reinício;
- o pool de conexões do Mongo é refeito, o que acrescenta ~1s ao reinício.

O DevTools **não vai para produção**: a dependência é `optional` e ele se desativa sozinho quando
roda a partir de um jar empacotado — que é exatamente o caso no Fly.

---

## Arquitetura

**Arquitetura hexagonal** (Ports & Adapters), com o container de DI declarado explicitamente.
O detalhamento completo, com o fluxo de um cadastro ponta a ponta e o modelo de dados, está em
[`docs/arquitetura.md`](docs/arquitetura.md).

A regra é uma só: **as dependências apontam sempre para dentro.** O domínio não conhece
ninguém; a aplicação conhece o domínio; os adapters conhecem a aplicação. Nunca o contrário.

```
backend/src/main/java/br/com/mariposa/
│
├── domain/                    ← Java puro. Zero Spring, zero Jackson, zero Mongo.
│   ├── model/
│   │   ├── vo/                   Cnpj, Cpf, Cep, Telefone, Email
│   │   ├── empresa/              Empresa (raiz do agregado), Endereco,
│   │   │                         Representante, AtividadeEconomica, enums
│   │   └── cnae/                 Cnae
│   └── exception/             DomainException e suas filhas
│
├── application/               ← Orquestra o domínio. Também sem Spring.
│   ├── port/in/               Casos de uso (o que o sistema faz)
│   │   └── command/           CadastrarEmpresaCommand, AtualizarEmpresaCommand, ...
│   ├── port/out/              Contratos do que o sistema precisa (banco, APIs)
│   ├── query/                 Modelos de leitura: FiltroEmpresas, PaginaEmpresas, ResumoEmpresas
│   └── service/               EmpresaService, CnaeService, ConsultaCnpjService
│
├── adapter/                   ← Onde o framework vive.
│   ├── in/rest/               Controllers, DTOs, mapper, tratamento de erro
│   ├── in/mcp/                Ferramentas @Tool, DTOs e mapper do MCP
│   ├── out/persistence/mongo/ Documentos, mappers e implementação dos repositórios
│   ├── out/http/opencnpj/     Cliente da Open CNPJ
│   ├── out/http/listacnae/    Cliente da Lista CNAE
│   └── out/seed/              Leitor do snapshot de CNAEs
│
└── config/                    ← O container: quem instancia e liga tudo.
    ├── ContainerDeCasosDeUso.java
    ├── ClientesHttpConfiguration.java
    ├── McpConfiguration.java
    ├── MongoConfiguration.java
    ├── WebConfiguration.java
    └── CnaeSeedRunner.java
```

### As portas

| Porta de entrada (driving) | O que faz |
|---|---|
| `CadastrarEmpresaUseCase` | Cadastra uma empresa nova |
| `AtualizarEmpresaUseCase` | Atualiza os dados cadastrais |
| `AlterarStatusEmpresaUseCase` | Ativa / desativa (desativação lógica) |
| `RemoverEmpresaUseCase` | Exclusão definitiva |
| `BuscarEmpresaUseCase` | Busca por id ou por CNPJ |
| `ListarEmpresasUseCase` | Listagem paginada e filtrada |
| `ObterResumoEmpresasUseCase` | Métricas do cabeçalho |
| `ConsultarCnpjUseCase` | Consulta a Receita e monta o rascunho |
| `ConsultarCnaeUseCase` | Busca no catálogo local |
| `SincronizarCnaesUseCase` | Replica o catálogo oficial |

| Porta de saída (driven) | Implementada por |
|---|---|
| `EmpresaRepositoryPort` | `EmpresaMongoAdapter` |
| `CnaeRepositoryPort` | `CnaeMongoAdapter` |
| `ConsultaCnpjPort` | `OpenCnpjAdapter` |
| `CatalogoCnaeExternoPort` | `ListaCnaeAdapter` |
| `SnapshotCnaePort` | `CnaeSnapshotAdapter` |

---

## O modelo de domínio

`Empresa` é a **raiz do agregado**. Ela não é um saco de getters e setters: as regras moram nela
e não há como construir uma empresa inválida.

**Invariantes garantidas pelo próprio objeto:**

- CNPJ válido (dígitos verificadores conferidos) e **imutável** — trocar o CNPJ seria outra empresa;
- razão social preenchida;
- endereço completo, com CEP válido;
- **pelo menos um representante legal**, com nome completo, CPF válido e telefone;
- CPFs de representantes não se repetem;
- no máximo um representante marcado como principal;
- **exatamente uma** atividade econômica principal;
- CNAEs sem duplicatas; a atividade principal fica sempre no início da lista;
- capital social nunca negativo.

**Value Objects** (`Cnpj`, `Cpf`, `Cep`, `Telefone`, `Email`) validam no construtor. Depois de
criar um `Cnpj`, ele é válido — o resto do sistema nunca precisa checar de novo:

```java
Cnpj cnpj = Cnpj.de("53.291.228/0001-44");  // normaliza e valida
cnpj.valor();      // "53291228000144"
cnpj.formatado();  // "53.291.228/0001-44"
cnpj.ehMatriz();   // true
```

---

## Decisões e o porquê de cada uma

### 1. O container de DI é explícito, não por anotação

`EmpresaService`, `CnaeService` e `ConsultaCnpjService` **não têm `@Service`**. Eles são
instanciados à mão em `config/ContainerDeCasosDeUso.java`:

```java
@Bean
public EmpresaService empresaService(
        EmpresaRepositoryPort empresaRepository,
        CnaeRepositoryPort cnaeRepository) {
    return new EmpresaService(empresaRepository, cnaeRepository);
}
```

Custa três linhas a mais e paga em três moedas: o núcleo não depende do Spring (dá para testá-lo
com `new` e fakes, sem subir contexto), a fiação do sistema fica visível num arquivo só em vez de
espalhada por anotações, e trocar um adapter vira mudar um argumento.

Os **adapters**, esses sim, continuam anotados (`@RestController`, `@Repository`, `@Component`) —
eles já pertencem ao mundo do framework.

### 2. Um serviço implementa várias portas de entrada

`EmpresaService` implementa sete interfaces. Todas operam sobre o mesmo agregado; quebrar em sete
classes de três linhas só criaria ruído. As **interfaces** continuam segregadas, então
`CnaeController` depende apenas de `ConsultarCnaeUseCase` e não enxerga o resto.

### 3. Os CNAEs são replicados, não consultados

A API Lista CNAE consome créditos. Então:

1. a lista completa foi buscada **uma vez** e versionada em `resources/data/cnaes.json`;
2. no boot, se a coleção estiver vazia, o snapshot é replicado para o MongoDB (`bulkOps` com upsert);
3. **todo o resto do sistema lê do MongoDB** — o autocomplete do formulário, o cadastro e a
   ferramenta MCP `buscar_cnaes`.

Cadastrar uma empresa nunca depende de rede externa. Se um CNAE não existe no catálogo local, o
cadastro falha cedo com mensagem clara (HTTP 422) em vez de gravar uma atividade sem descrição.

Para atualizar o catálogo: `POST /api/v1/cnaes/sincronizar?origem=api`.

> A API devolve o código como **número inteiro**, o que come o zero à esquerda: "Cultivo de arroz"
> chega como `111301` em vez de `0111301`. A normalização para 7 dígitos acontece na fronteira do
> domínio, em `AtividadeEconomica.normalizarCodigo`.

### 4. O adapter higieniza os dados externos

A Open CNPJ devolve datas sentinela (`"0000-00-00"`), telefones fantasma (DDD `"0000"`), capital
social com vírgula decimal (`"20000,00"`) e strings vazias no lugar de `null`. Tudo isso morre
dentro de `OpenCnpjAdapter` e **nunca atravessa a porta**. O que sai de lá é
`DadosEmpresaReceita`, já com tipos de domínio.

### 5. O rascunho de cadastro é honesto sobre o que falta

A Receita não fornece CPF completo (`"***763352**"`) nem telefone pessoal do sócio. Em vez de
fingir que o formulário está pronto, `ConsultarCnpjUseCase.rascunhar()` devolve uma lista de
**pendências** legíveis, exibida no formulário e entregue à IA via MCP:

```
"Informe o CPF completo de PABLO DE SOUSA BARROS ESCURRA
 (a Receita devolve mascarado: ***763352**)."
```

### 6. Desativar ≠ apagar

`desativar()` é lógico — o registro continua no banco e sai só do fluxo operacional. `remover()`
apaga de verdade. A UI pede confirmação explícita para apagar e sugere desativar; a descrição da
ferramenta MCP `remover_empresa` diz ao modelo para confirmar com o usuário antes de chamar.

### 7. `BigDecimal` gravado como `Decimal128`

Por padrão o Spring Data grava `BigDecimal` como **string**, para não perder precisão. O efeito
colateral é que `capitalSocial` sai fora de `$sum` e de ordenação numérica — foi exatamente o que
quebrou o total do resumo na primeira versão. `MongoConfiguration` troca para `Decimal128`, e a
agregação usa `$toDecimal` para continuar funcionando com documentos gravados antes dessa mudança.

### 8. Virtual threads (Java 21)

`spring.threads.virtual.enabled=true`. Cada requisição roda em uma virtual thread, então as
chamadas bloqueantes às APIs externas deixam de custar uma thread de plataforma.

---

## Backend

**Java 21 · Spring Boot 3.5 · MongoDB · Spring AI MCP**

> Novo em Spring? [`docs/por-que-spring.md`](docs/por-que-spring.md) explica o que o framework faz
> por nós aqui — e por que ele fica deliberadamente **fora** do domínio e dos casos de uso.

Recursos modernos usados de propósito: `record` para VOs e DTOs, `sealed`/`enum` com
comportamento, text blocks, `SequencedCollection` (`getFirst()`), virtual threads, `RestClient`
(o sucessor do `RestTemplate`).

### API REST

Base: `/api/v1`. Detalhes e exemplos em [`docs/api.md`](docs/api.md).

| Método | Rota | O que faz |
|---|---|---|
| `GET` | `/empresas` | Lista com filtros (`termo`, `status`, `uf`, `cnae`) e paginação |
| `GET` | `/empresas/resumo` | Métricas do cabeçalho |
| `GET` | `/empresas/{id}` | Detalhe |
| `GET` | `/empresas/cnpj/{cnpj}` | Busca por CNPJ |
| `POST` | `/empresas` | Cadastra |
| `PUT` | `/empresas/{id}` | Atualiza |
| `PATCH` | `/empresas/{id}/ativar` | Reativa |
| `PATCH` | `/empresas/{id}/desativar` | Desativa (lógico) |
| `DELETE` | `/empresas/{id}` | Remove definitivamente |
| `GET` | `/cnaes?termo=&limite=` | Busca no catálogo local |
| `POST` | `/cnaes/sincronizar?origem=` | Replica o catálogo (`arquivo` ou `api`) |
| `GET` | `/consulta-cnpj/{cnpj}` | Rascunho pré-preenchido a partir da Receita |
| `GET` | `/metricas/resumo` | Desempenho: volume, p50/p95, operações lentas, erros |
| `GET` | `/metricas/chamadas` | Últimas chamadas registradas |
| `GET` | `/metricas/inicializacoes` | Histórico de boots |

**Observabilidade.** Cada requisição REST e cada ferramenta MCP viram um evento em
`metricas_chamadas`; cada boot vira um registro em `metricas_inicializacoes`. A escrita é
assíncrona e em lote, e falha em silêncio — métrica nunca pode derrubar o que ela mede.
Detalhes em [`docs/metricas.md`](docs/metricas.md).

### Erros

Envelope único, com código estável por máquina:

```json
{
  "codigo": "EMPRESA_JA_CADASTRADA",
  "mensagem": "Ja existe uma empresa cadastrada com o CNPJ 53.291.228/0001-44",
  "status": 409,
  "caminho": "/api/v1/empresas",
  "momento": "2026-08-16T02:49:59.935939Z"
}
```

| Código | HTTP |
|---|---|
| `VALIDACAO`, `PAYLOAD_INVALIDO`, `CORPO_INVALIDO` | 400 |
| `EMPRESA_NAO_ENCONTRADA`, `CNPJ_NAO_ENCONTRADO` | 404 |
| `EMPRESA_JA_CADASTRADA` | 409 |
| `CNAE_NAO_ENCONTRADO` | 422 |
| `CONSULTA_EXTERNA_FALHOU` | 502 |
| `ERRO_INTERNO` | 500 |

O mapeamento excecao→status é decisão **do adapter REST**. O mesmo
`EmpresaNaoEncontradaException` vira 404 aqui e uma mensagem de erro JSON-RPC no adapter MCP.

---

## Frontend

**React 19 · Vite · TypeScript · Tailwind v4 · shadcn/ui · React Hook Form · Zod · TanStack Query**

```
frontend/src/
├── components/ui/        shadcn/ui vendorizado (o modelo copy-paste da lib)
├── components/layout/    Menu lateral, shell da aplicação, cabeçalho de página
├── features/empresas/    A tela: resumo, tabela, formulário, combobox de CNAE
├── features/integracoes/ Página de referência das integrações
├── hooks/                TanStack Query + debounce
├── lib/                  Cliente HTTP, máscaras, validadores
├── schemas/              Zod
└── types/                Espelho dos DTOs do backend
```

**A tela de empresas tem:**

- cabeçalho com 5 métricas — cadastradas, ativas, inativas, novas em 30 dias e capital social
  somado, com UF e CNAE líderes como detalhe;
- busca por razão social / nome fantasia / CNPJ, com filtros de status e UF, tudo com debounce;
- tabela com paginação e menu de ações por linha: **editar, desativar/reativar e apagar** (apagar
  pede confirmação explícita);
- formulário em diálogo, com **busca de CNPJ**: digite, clique em *Buscar* e razão social,
  endereço, porte, capital e CNAEs se preenchem sozinhos; o que a Receita não fornece aparece
  como pendência destacada;
- autocomplete de CNAE lendo o catálogo local (aceita `6202` ou `desenvolvimento`, e a busca
  ignora acentos);
- máscaras ao vivo de CNPJ, CPF, telefone e CEP.

**Validação em duas camadas.** O Zod valida CNPJ e CPF com o mesmo algoritmo de dígito verificador
do backend — não para substituir a validação do domínio, que continua sendo a fonte da verdade,
mas para dar feedback instantâneo sem ida e volta ao servidor.

### Apontando para um backend

Uma variável só, `VITE_API_URL` (em `frontend/.env`), e uma fonte de verdade,
`src/lib/config.ts`. Nenhuma URL de backend é escrita à mão em componente.

```bash
VITE_API_URL=http://localhost:8080              # backend local
VITE_API_URL=https://mariposa-backend.fly.dev   # backend publicado
```

Ela tem dois papéis, e a diferença importa:

| | Requisições da SPA | URL exibida (MCP, Swagger) |
|---|---|---|
| **dev** | relativas (`/api/v1`) → proxy do Vite → `VITE_API_URL` | `VITE_API_URL` |
| **build** | absolutas: `VITE_API_URL` + `/api/v1` | `VITE_API_URL` |

Em desenvolvimento o navegador só fala com o Vite, então **não há CORS** — nem apontando para o
backend publicado. No build de produção as chamadas são diretas, e aí a origem do frontend precisa
estar em `CORS_ORIGINS` no backend.

---

## MCP

O servidor MCP roda em **Streamable HTTP** (a especificação atual, não o SSE legado) no endpoint
`/mcp`, no mesmo processo do backend. Detalhes e exemplos em [`docs/mcp.md`](docs/mcp.md).

**11 ferramentas**, todas consumindo as mesmas portas de entrada do controller REST:

| Ferramenta | O que faz |
|---|---|
| `listar_empresas` | Lista com busca e filtros |
| `buscar_empresa` | Busca por id ou CNPJ |
| `resumo_empresas` | Métricas gerais |
| `cadastrar_empresa` | Cadastra |
| `atualizar_empresa` | Atualiza |
| `ativar_empresa` / `desativar_empresa` | Alterna o status |
| `remover_empresa` | Exclusão definitiva (a descrição instrui o modelo a confirmar antes) |
| `consultar_cnpj` | Consulta a Receita e devolve o rascunho + pendências |
| `buscar_cnaes` | Busca no catálogo local |
| `sincronizar_cnaes` | Replica o catálogo |

O servidor publica `instructions` no `initialize`, ensinando o fluxo recomendado ao modelo:
consultar o CNPJ → perguntar CPF e telefone do representante → escolher o CNAE no catálogo →
cadastrar.

As descrições de `@Tool` e `@ToolParam` viram o JSON Schema publicado em `tools/list` — ou seja,
**são interface pública**. Escreva-as pensando em quem vai chamar a ferramenta sem ler o código.

Para conferir rapidamente:

```bash
make mcp-tools
```

**Conectando um cliente MCP** (ex.: Claude Code):

```bash
claude mcp add --transport http mariposa http://localhost:8080/mcp
```

---

## Testes

```bash
make test        # backend: domínio, casos de uso e arquitetura
make typecheck   # frontend
make check       # os dois
```

**46 testes**, em três níveis:

1. **Domínio** — `new` puro, sem framework. Valida invariantes do agregado e dos VOs.
2. **Casos de uso** — `EmpresaService` com **fakes em memória** das portas de saída. Sem Mongo,
   sem Docker, sem contexto do Spring. Essa é a prova prática do benefício da arquitetura: para
   testar tudo, basta implementar as interfaces.
3. **Arquitetura (ArchUnit)** — 8 regras que travam o desenho:
   - as camadas respeitam a direção das dependências;
   - o domínio não conhece Spring, Jackson, JPA nem Swagger;
   - o domínio não conhece a aplicação nem os adapters;
   - a aplicação não conhece os adapters;
   - os serviços de aplicação não usam anotações do Spring;
   - um adapter de entrada não fala com um de saída (nada de controller indo direto ao banco);
   - as portas são interfaces;
   - `*Document` não vaza para fora do adapter de persistência.

Sem o terceiro nível, a primeira `@Autowired` no domínio passaria despercebida e a arquitetura
hexagonal viraria só um diagrama no README. Aqui ela é verificada a cada build.

---

## Deploy

Backend no **Fly.io**, via Docker multi-stage (JDK só no build; a imagem final roda JRE Alpine com
usuário sem privilégios). Passo a passo em [`docs/deploy.md`](docs/deploy.md).

```bash
make secrets   # envia MONGODB_CON_STRING e TOKEN_API_LISTA_CNAE para o Fly
make deploy
make logs
```

**Ambientes publicados:**

| | URL | Health |
|---|---|---|
| Spring | https://mariposa-backend.fly.dev | `/actuator/health` |
| Quarkus | https://mariposa-backend-quarkus.fly.dev | `/q/health` |

Os dois expõem `/api/v1` e `/mcp`, em bancos separados (`mariposa` e `mariposa_quarkus`).
Comparação e medições em [`docs/quarkus-vs-spring.md`](docs/quarkus-vs-spring.md).

> Roda com **uma máquina só**: as sessões MCP vivem em memória, então duas
> máquinas fariam o cliente de IA perder a sessão quando o balanceador trocasse
> de destino. Veja o comentário em `backend/fly.toml`.

Os segredos **nunca** entram em `fly.toml` nem no repositório — vão por `fly secrets`.

---

## Como evoluir o sistema

O caminho depende de onde a mudança pertence. Use isto como bússola:

**Uma regra de negócio nova** → `domain/`. Se é invariante da empresa, vai em `Empresa.validar()`
ou vira um método de comportamento. Escreva o teste em `domain/EmpresaTest.java` primeiro; ele
roda em milissegundos.

**Uma operação nova** (ex.: "arquivar empresa") →
1. crie a porta em `application/port/in/`;
2. implemente em `EmpresaService`;
3. exponha nos **dois** adapters — um método no `EmpresaController` e um `@Tool` no
   `EmpresaMcpTools`. Se você expôs só num, a paridade REST/MCP quebrou.

**Trocar o banco** (Mongo → Postgres) → escreva um `EmpresaJpaAdapter implements
EmpresaRepositoryPort`, troque o `@Bean` em `ContainerDeCasosDeUso` e apague o adapter antigo.
Nenhuma linha de domínio ou de caso de uso muda. Os testes de aplicação continuam passando sem
alteração, porque eles nunca conheceram o Mongo.

**Uma fonte de dados nova** (ex.: consulta de CEP) → uma porta em `application/port/out/`, um
adapter em `adapter/out/http/`, um `RestClient` em `ClientesHttpConfiguration`. Lembre de
higienizar a resposta **dentro** do adapter.

**Uma entidade nova** (ex.: contratos) → replique a fatia vertical: `domain/model/contrato/`,
portas, serviço, adapter Mongo, controller, ferramentas MCP. As regras do ArchUnit já cobrem o
pacote novo automaticamente.

**Um campo novo no formulário** → `schemas/empresa.ts` (Zod) → `empresa-form.tsx` → `types/api.ts`
→ e do lado Java: DTO de request, command, domínio, documento e mapper.

### Coisas que ainda não estão aqui

Uma lista honesta do que um sistema em produção pediria e este ainda não tem:

- **autenticação e autorização** — hoje a API e o MCP são abertos. O caminho natural é Spring
  Security com JWT no REST e um token no header do MCP;
- **multi-tenant** — nada separa dados por cliente;
- **auditoria** — quem alterou o quê e quando; `criadoEm`/`atualizadoEm` são só o começo;
- **testes de integração** com Testcontainers para os adapters Mongo e HTTP;
- **paginação por cursor** — `skip/limit` degrada em coleções grandes;
- **cache** do catálogo de CNAEs em memória (hoje toda busca vai ao Mongo);
- **rate limiting** nas chamadas à Open CNPJ, que é pública e tem limite;
- **CI** — o `make check` já é o comando; falta o workflow que o executa a cada push.

---

## Licença

MIT — veja [LICENSE](LICENSE).
