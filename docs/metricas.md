# Métricas

> **Análise dos dados já coletados:**
> [`analise-metricas-2026-08-16.md`](analise-metricas-2026-08-16.md)

O backend registra dois tipos de evento no MongoDB: **cada inicialização** da aplicação e **cada
chamada** atendida — tanto pela API REST quanto pelas ferramentas MCP.

---

## As coleções

| Coleção | O que guarda | TTL |
|---|---|---|
| `metricas_inicializacoes` | um registro por boot | 90 dias |
| `metricas_chamadas` | um registro por requisição/ferramenta | 30 dias |

O TTL é um índice do próprio MongoDB: ele apaga os documentos vencidos sozinho. Sem isso, uma
coleção que recebe um registro por requisição cresceria para sempre.

### `metricas_chamadas`

```js
{
  _id: "uuid",
  instante: ISODate("2026-08-16T17:40:18Z"),   // índice TTL (30d) + composto com canal
  canal: "REST",                                // REST | MCP
  operacao: "GET /api/v1/empresas/{id}",        // índice
  metodo: "GET",                                // nulo no MCP
  status: 404,                                  // nulo no MCP
  duracaoMs: 184,
  sucesso: false,
  codigoErro: "EMPRESA_NAO_ENCONTRADA",
  instancia: "784ed665c27e68"                   // máquina do Fly, ou hostname local
}
```

Repare em `operacao`: guardamos o **padrão da rota**, não o caminho concreto. Se registrássemos
`/api/v1/empresas/8d079eaa-...`, cada empresa viraria uma operação distinta e qualquer agrupamento
perderia o sentido.

O `codigoErro` vem do `GlobalExceptionHandler`, que deixa o código numa propriedade da requisição
para o interceptor ler. Sem isso, a métrica saberia apenas que houve um 409 — e não que ele foi um
`EMPRESA_JA_CADASTRADA`.

### `metricas_inicializacoes`

```js
{
  instante: ISODate(...),
  aplicacao: "mariposa-backend", versao: "0.1.0",
  ambiente: "fly", instancia: "784ed665c27e68", regiao: "gru",
  tempoStartupMs: 7451,      // até o contexto do Spring ficar pronto
  tempoJvmMs: 7675,          // uptime total do processo
  versaoJava: "21.0.4", sistemaOperacional: "Linux aarch64",
  processadores: 10, memoriaMaximaMb: 4096,
  ferramentasMcp: 13, cnaesNoCatalogo: 1359
}
```

`tempoJvmMs - tempoStartupMs` é o que aconteceu **antes** do Spring assumir (JVM, classloading).
Localmente dá ~220ms.

Isso também distingue **cold start de restart quente**. Um restart do DevTools aparece assim:

```
startup=3746ms  jvm=75545ms   ← o processo já estava de pé há 75s
startup=7451ms  jvm=7675ms    ← boot frio de verdade
```

No Fly, onde a máquina hiberna e acorda, cada registro com `jvm ≈ startup` é um cold start medido.

---

## Como a coleta não atrapalha o que mede

Esta é a decisão de engenharia central aqui. A escrita acontece no meio do caminho de **toda**
requisição — se fosse síncrona, cada chamada da API pagaria uma ida ao Atlas, e a métrica viraria
o gargalo que deveria medir.

Por isso `MetricaMongoAdapter`:

1. **enfileira** o evento numa fila limitada (10.000) com `offer()`, que nunca bloqueia;
2. se a fila estiver cheia, **descarta** e conta o descarte — preferimos perder métrica a segurar
   requisição;
3. uma thread de fundo (daemon) drena a fila a cada 2s e grava em **lote**;
4. no shutdown, o que sobrou é gravado antes de sair.

E `MetricaService` engole qualquer exceção da coleta: um Mongo indisponível deve custar métricas
perdidas, jamais uma requisição com erro 500. A **análise**, ao contrário, propaga erros
normalmente — quem consulta o resumo quer saber se a consulta falhou.

```
mariposa.metricas.habilitadas: true       # METRICAS_HABILITADAS=false desliga tudo
mariposa.metricas.tamanho-fila: 10000
mariposa.metricas.intervalo-descarga-ms: 2000
```

---

## Como o MCP é medido pelo nome da ferramenta

Toda chamada MCP é um `POST /mcp`. Medido pelo interceptor HTTP, o resumo mostraria uma única
operação gigante em vez de dizer **qual** ferramenta a IA usou.

A solução é um decorador: `McpMetricas.instrumentar()` envolve cada `ToolCallback` num
`ToolCallbackComMetricas`, que cronometra e registra o nome real. O Spring AI não percebe — ele
continua vendo um `ToolCallbackProvider` comum.

Um detalhe que só apareceu testando: o Spring AI invoca a ferramenta por reflexão e **envolve** a
exceção lançada. Um `catch (DomainException)` direto nunca casava, e toda falha de negócio era
registrada como `ERRO_INTERNO`. O decorador percorre a cadeia de causas até achar a
`DomainException` real.

---

## Consultando

### REST

```http
GET /api/v1/metricas/resumo?horas=24&canal=REST&operacao=...
GET /api/v1/metricas/chamadas?horas=1&apenasErros=true&limite=50
GET /api/v1/metricas/inicializacoes?limite=20
```

Estas rotas **não são medidas** — o interceptor as ignora, para consultar o painel não inflar os
próprios números. Também ficam de fora `/actuator`, `/swagger-ui` e `/v3/api-docs`.

```json
{
  "totalChamadas": 26, "sucessos": 21, "falhas": 5,
  "duracaoMediaMs": 228.0, "p50Ms": 156, "p95Ms": 206, "duracaoMaximaMs": 1315,
  "chamadasLentas": 1,
  "porCanal": [
    { "canal": "REST", "chamadas": 12, "duracaoMediaMs": 255.8, "falhas": 2 },
    { "canal": "MCP",  "chamadas": 5,  "duracaoMediaMs": 161.4, "falhas": 1 }
  ],
  "topPorVolume": [
    { "canal": "REST", "operacao": "GET /api/v1/empresas", "chamadas": 9, "duracaoMediaMs": 160.8, "falhas": 0 }
  ],
  "erros": [
    { "codigo": "EMPRESA_NAO_ENCONTRADA", "ocorrencias": 3, "ultimaOperacao": "buscar_empresa" }
  ]
}
```

**Por que p95 e não só média.** A média esconde o usuário que espera: 9 chamadas de 150ms e 1 de
1300ms dão média de 265ms, um número que não descreve ninguém. O p95 diz "95% terminaram em até
X" — é o que revela a cauda.

O p95 é calculado pelo acumulador `$percentile` do MongoDB 7+, dentro do banco. Os eventos brutos
nunca vêm para a memória da aplicação.

### MCP

Duas ferramentas, para você conversar com a IA sobre o próprio sistema:

| Ferramenta | Pergunta que responde |
|---|---|
| `resumo_metricas` | "como esteve a API nas últimas 6 horas?" · "qual operação está mais lenta?" |
| `metricas_inicializacao` | "quanto tempo o sistema leva para subir?" · "houve regressão no boot?" |

---

## Onde cada peça mora

A fatia segue a mesma arquitetura do resto — as regras do ArchUnit valem para ela também.

```
domain/model/metrica/          EventoChamada, EventoInicializacao, CanalOrigem
application/port/in/           RegistrarMetricasUseCase, ConsultarMetricasUseCase
application/port/out/          MetricaRepositoryPort
application/query/             FiltroMetricas, ResumoMetricas
application/service/           MetricaService
adapter/in/rest/               MetricaHttpInterceptor, MetricaController
adapter/in/mcp/                ToolCallbackComMetricas, McpMetricas, MetricasMcpTools
adapter/out/persistence/mongo/ MetricaMongoAdapter + documentos + mapper
config/                        IdentidadeInstancia, MetricaInicializacaoRunner
```

`EventoChamada` e `EventoInicializacao` são **eventos**: imutáveis e sobre o passado. Não têm
comportamento para mudar estado, só leitura e umas poucas perguntas (`ehLenta()`,
`tempoAntesDoSpringMs()`).

---

## Consultas úteis direto no Mongo

```js
// operações mais lentas nas últimas 24h
db.metricas_chamadas.aggregate([
  { $match: { instante: { $gte: new Date(Date.now() - 864e5) } } },
  { $group: { _id: { canal: "$canal", operacao: "$operacao" },
              n: { $sum: 1 }, media: { $avg: "$duracaoMs" }, max: { $max: "$duracaoMs" } } },
  { $sort: { media: -1 } }, { $limit: 10 }
])

// evolução do tempo de boot
db.metricas_inicializacoes.find({}, { instante: 1, tempoStartupMs: 1, ambiente: 1, instancia: 1 })
  .sort({ instante: -1 }).limit(20)

// cold starts no Fly (jvm ≈ startup)
db.metricas_inicializacoes.find({ ambiente: "fly",
  $expr: { $lt: [{ $subtract: ["$tempoJvmMs", "$tempoStartupMs"] }, 1000] } })
```

---

## Limitações conhecidas

- **Sem autenticação.** As rotas de métricas estão abertas como o resto da API — expõem rotas,
  volumes e erros. É mais um motivo para o item de autenticação sair da fila.
- **Descarte silencioso.** Sob rajada, eventos são perdidos por design. O contador está em
  `MetricaRepositoryPort.eventosDescartados()`, mas ainda não é exposto por endpoint.
- **Chamadas externas não são medidas.** Sabemos que `GET /consulta-cnpj/{cnpj}` levou 1315ms, mas
  não quanto disso foi a Open CNPJ. Instrumentar os `RestClient` de saída seria o próximo passo.
- **Sem painel.** Os dados existem e são consultáveis; não há tela. O caminho natural é uma página
  "Métricas" no frontend consumindo `/api/v1/metricas/resumo`.
