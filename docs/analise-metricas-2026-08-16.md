# Análise de métricas — 16/08/2026

Primeiro relatório a partir dos dados reais coletados em produção
(`mariposa-backend.fly.dev`), depois que a instrumentação entrou no ar.

**Janela:** 16/08/2026, 17:45 → 18:15 UTC (30 min) · **98 chamadas** · **2 inicializações**
**Fonte:** coleções `metricas_chamadas` e `metricas_inicializacoes` do banco `mariposa`

> **Sobre a amostra:** são 98 chamadas de tráfego de teste e uso manual, não carga real de
> produção. Serve como **linha de base** — números para comparar depois, não para tirar conclusões
> estatísticas.

---

## Resumo

| Métrica | Valor |
|---|---|
| Chamadas | 98 (81 REST · 17 MCP) |
| Taxa de sucesso | 93,9% (92 ok · 6 falhas) |
| Latência p50 | 131 ms |
| Latência p95 | 1.001 ms |
| Latência máxima | 1.264 ms |
| Chamadas > 1s | 5 |
| Instâncias | 1 (`d891249b170628`, região `gru`) |

A distância entre p50 (131 ms) e p95 (1.001 ms) é o dado mais informativo: **a maioria das
chamadas é rápida, mas a cauda é ~7,6× mais lenta.** A média (304 ms) não descreve nem um grupo
nem outro — é exatamente o caso em que média sozinha engana.

---

## 1. Cold start no Fly é de 30 segundos

| Ambiente | CPUs | Memória | Startup Spring | JVM total | 1ª requisição |
|---|---|---|---|---|---|
| Local | 10 | 4.096 MB | 7.451 ms | 7.675 ms | — |
| **Fly** | **1** | **311 MB** | **22.875 ms** | **26.425 ms** | **30,5 s** |

O boot no Fly é **3× mais lento** que local, e a primeira requisição depois da hibernação levou
**30,5 segundos**.

A causa está na própria tabela: 1 vCPU contra 10, e 311 MB de heap contra 4.096 MB. O boot do
Spring é dominado por trabalho de CPU (classloading, criação de beans, geração dos schemas MCP),
e é justamente aí que a máquina compartilhada do Fly é fraca.

Com `auto_stop_machines = "stop"`, a máquina hiberna sem tráfego. Quem chegar depois disso espera
meio minuto — **e um cliente MCP provavelmente estoura o timeout antes de conectar.**

Numa medição posterior, com a máquina já quente, a mesma requisição levou **0,23 s**. A diferença
entre 0,23 s e 30,5 s é inteiramente hibernação.

**Opções:**

| Opção | Efeito | Custo |
|---|---|---|
| `min_machines_running = 1` | Elimina o cold start | Máquina sempre ligada |
| Manter como está | Cold start de 30 s no primeiro acesso | Menor |
| GraalVM native image | Boot em milissegundos | Build muito mais lento |

---

## 2. `GET /empresas/resumo` é a rota mais lenta

| Operação | n | média | p50 | p95 | máx |
|---|---|---|---|---|---|
| `GET /api/v1/empresas/resumo` | 10 | **929 ms** | 854 ms | 1.264 ms | 1.264 ms |
| `GET /api/v1/consulta-cnpj/{cnpj}` | 1 | 717 ms | — | — | 717 ms |
| `GET /api/v1/empresas` | 12 | 336 ms | 252 ms | 1.154 ms | 1.154 ms |
| `GET /api/v1/cnaes` | 50 | 190 ms | 126 ms | 851 ms | 876 ms |
| `GET /api/v1/empresas/{id}` | 6 | 141 ms | 131 ms | 181 ms | 181 ms |

`/empresas/resumo` é **7× mais lenta** que a mediana geral (929 ms contra 131 ms), e a razão é estrutural: ela dispara
**seis operações** no Mongo — três `count`, uma agregação de somas, uma de agrupamento por UF e
uma de agrupamento por CNAE principal — com 1 vCPU disponível.

O detalhe que a torna prioritária: é a **primeira chamada da tela de empresas**. O usuário paga
esse tempo antes de ver qualquer coisa.

Caminhos possíveis: consolidar as seis operações em uma agregação com `$facet`, ou cachear o
resumo por alguns segundos.

> Note que `GET /api/v1/cnaes` aparece 50 vezes — é o autocomplete de CNAE do formulário, uma
> chamada por busca. Com média de 190 ms, está adequado; se incomodar, o alvo é o debounce no
> frontend, não o backend.

---

## 3. Bug encontrado: `atualizar_empresa` apaga dados em silêncio

Este é o achado que justifica o esforço da instrumentação. Os dados mostraram:

```
18:08:30  MCP  atualizar_empresa  129ms  VALIDACAO
18:08:34  MCP  atualizar_empresa  122ms  VALIDACAO
18:09:17  MCP  atualizar_empresa  135ms  VALIDACAO
18:09:59  MCP  atualizar_empresa  120ms  VALIDACAO
```

Quatro tentativas seguidas de atualizar uma empresa pelo MCP, todas falhando em ~125 ms. Reproduzi
localmente e encontrei **dois problemas distintos**, ambos em `EmpresaMcpTools.atualizarEmpresa`.

### 3a. Campos omitidos são apagados (grave)

A descrição da ferramenta promete:

> *"Informe apenas o que muda: endereco, CNAEs e representantes em branco preservam os valores
> atuais."*

Isso vale para `endereco`, CNAEs e representantes — mas **não** para os campos escalares. Eles vão
direto para `atualizarDadosCadastrais()`, que sobrescreve tudo, inclusive com `null`.

Reproduzido:

```
ANTES                              DEPOIS (atualizar_empresa com apenas razaoSocial)
razaoSocial : SOLICITI LTDA        razaoSocial : SOLICITI SOLUCOES LTDA
nomeFantasia: SOLICITI             nomeFantasia: null      ← apagado
porte       : ME                   porte       : NAO_INFORMADO  ← apagado
capital     : 20000                capital     : 0         ← apagado
email       : contato@...          email       : null      ← apagado
dataAbertura: 2023-12-22           dataAbertura: null      ← apagado
```

E a ferramenta respondeu **`"sucesso": true`**. Perda silenciosa de dados: nada no retorno indica
que cinco campos foram zerados.

O mesmo vale para `PUT /api/v1/empresas/{id}` na API REST — a semântica de `PUT` é de fato
"substitua o recurso inteiro", então ali é defensável. No MCP, cuja descrição promete atualização
parcial, é um bug.

### 3b. `razaoSocial` é obrigatório apesar da descrição

Omitir `razaoSocial` faz o agregado recusar com *"Razao social e obrigatoria"* — que é a
invariante funcionando corretamente. O problema é a ferramenta prometer atualização parcial e
depois exigir um campo.

Cenários confirmados:

| Payload | Resultado |
|---|---|
| `razaoSocial` + `representantes` completos | ✅ sucesso — **mas apaga os demais campos** |
| sem `razaoSocial` | ❌ `VALIDACAO`: "Razao social e obrigatoria" |
| representante sem CPF | ❌ `VALIDACAO`: "CPF e obrigatorio" |

As 4 falhas de 18:08–18:09 são um destes dois últimos casos.

### Correção sugerida

Fazer `atualizar_empresa` **carregar a empresa atual e aplicar só o que foi informado**, em vez de
sobrescrever com `null`. Um `AtualizacaoParcialCommand` com `Optional` por campo distingue
"não informado" de "limpar", que hoje são a mesma coisa.

---

## 4. A própria métrica precisa de mais contexto

`VALIDACAO` apareceu 4 vezes, mas o código sozinho **não diz qual validação falhou** — foi preciso
reproduzir localmente para descobrir que havia duas causas diferentes.

Guardar a mensagem da exceção (truncada) ao lado do código resolveria. É a primeira melhoria a
fazer na instrumentação.

---

## 5. Distribuição por canal

| Canal | Chamadas | Média | p50 | Falhas |
|---|---|---|---|---|
| REST | 81 | 307 ms | 130 ms | 1 |
| MCP | 17 | 291 ms | 135 ms | 5 |

Os dois canais têm **latência praticamente idêntica** — o que é a confirmação empírica de que
compartilham o mesmo núcleo. A diferença está nas falhas: 29% das chamadas MCP falharam contra
1,2% das REST, e todas concentradas no `atualizar_empresa` da seção 3.

Ferramentas MCP mais lentas:

| Ferramenta | n | média |
|---|---|---|
| `resumo_metricas` | 1 | 1.069 ms |
| `consultar_cnpj` | 1 | 986 ms |
| `cadastrar_empresa` | 1 | 568 ms |
| `listar_empresas` | 1 | 290 ms |
| `buscar_cnaes` | 1 | 139 ms |

`consultar_cnpj` a 986 ms inclui a ida à Open CNPJ — não dá para separar hoje, porque as chamadas
externas não são instrumentadas (ver limitações).

---

## Erros no período

| Código | Ocorrências | Origem |
|---|---|---|
| `VALIDACAO` | 4 | `atualizar_empresa` (MCP) — seção 3 |
| `EMPRESA_NAO_ENCONTRADA` | 2 | testes propositais de 404 |

Nenhum `ERRO_INTERNO` e nenhum 5xx: das 81 chamadas REST, 80 responderam 200 e uma respondeu 404.

---

## Ações sugeridas, por prioridade

| # | Ação | Por quê |
|---|---|---|
| 1 | Corrigir `atualizar_empresa` (§3) | Perda silenciosa de dados |
| 2 | Guardar a mensagem do erro na métrica (§4) | Hoje `VALIDACAO` não é diagnosticável |
| 3 | Decidir sobre o cold start (§1) | 30 s no primeiro acesso |
| 4 | Otimizar `/empresas/resumo` (§2) | Primeira chamada da tela principal |
| 5 | Instrumentar chamadas externas | Separar nosso tempo do tempo da Receita |
| 6 | Autenticação | `/api/v1/metricas` expõe rotas, volumes e erros |

---

## Limitações desta análise

- **Amostra pequena e sintética** (98 chamadas em 30 min). Serve como linha de base, não como
  perfil de uso.
- **Chamadas externas não instrumentadas** — de 986 ms em `consultar_cnpj`, não sabemos quanto foi
  a Open CNPJ.
- **Uma instância só**, então nada aqui diz respeito a comportamento sob concorrência.
- **Sem dados de fila** — `eventosDescartados()` existe mas não é exposto; neste volume,
  certamente zero.
- Os percentis do resumo da API usam `$percentile` aproximado do MongoDB; os desta análise foram
  calculados sobre os 98 registros brutos. Pequenas diferenças entre os dois são esperadas.

---

## Como reproduzir

```bash
U=https://mariposa-backend.fly.dev
curl -s "$U/api/v1/metricas/resumo?horas=24" | python3 -m json.tool
curl -s "$U/api/v1/metricas/chamadas?horas=24&limite=500" -o chamadas.json
curl -s "$U/api/v1/metricas/inicializacoes?limite=100" -o boots.json
```

Ou pergunte à IA via MCP: `resumo_metricas` e `metricas_inicializacao`.

Ver [`metricas.md`](metricas.md) para como a coleta funciona.
