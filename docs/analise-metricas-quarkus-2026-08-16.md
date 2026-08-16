# Análise de métricas — Quarkus, 16/08/2026

Primeiro relatório do `backend-quarkus` em produção (`mariposa-backend-quarkus.fly.dev`), logo
após o deploy.

**Janela:** 16/08/2026, 19:28 → 20:18 UTC · **79 chamadas** · **11 inicializações**
**Fonte:** coleções `metricas_chamadas` e `metricas_inicializacoes` do banco `mariposa_quarkus`

> Diferente do relatório do Spring, **aqui há uso real**: o frontend local apontado para este
> backend e um cliente MCP (Perplexity) executando operações de cadastro por conversa.

---

## Separando o joio: nem tudo veio do Fly

O campo `instancia` revelou que a janela mistura duas origens — o mesmo banco recebeu métricas da
instância local (meus testes durante o desenvolvimento) e da máquina no Fly.

| Instância | Chamadas | Origem |
|---|---|---|
| `2874de1b95d698` | **51** | Fly — uso real |
| `192.168.0.4` | 28 | local — testes de desenvolvimento |

**Todo o resto deste relatório considera apenas as 51 chamadas do Fly.** Sem essa separação, os
números do desenvolvimento contaminariam a leitura de produção — e essa é a primeira utilidade
concreta de gravar `instancia` em cada evento.

---

## Resumo (somente Fly)

| Métrica | Valor |
|---|---|
| Chamadas | 51 (46 REST · 5 MCP) |
| Taxa de sucesso | **98,0%** (50 ok · 1 falha) |
| Latência p50 | 136 ms |
| Latência p95 | 863 ms |
| Latência máxima | 992 ms |
| Chamadas > 1s | 0 |
| Empresas cadastradas | 1, com **2 representantes** |

A única falha foi um `EMPRESA_NAO_ENCONTRADA` (404) de um teste meu de verificação pós-deploy.
**Nenhuma operação do uso real falhou.**

---

## A sessão MCP, do jeito que aconteceu

Este é o dado mais interessante do relatório. As cinco chamadas MCP, em ordem:

```
20:08:24   consultar_cnpj        863 ms   ok
20:12:45   consultar_cnpj        732 ms   ok
20:13:29   cadastrar_empresa     482 ms   ok
20:15:54   buscar_empresa        123 ms   ok
20:16:06   atualizar_empresa     241 ms   ok
```

**Cinco chamadas, zero falhas.** E os intervalos contam o resto: 4 minutos entre a primeira
consulta e a segunda, 44 segundos até o cadastro, 2 minutos até buscar de novo — são as pausas da
conversa entre a pessoa e a IA, não latência do sistema.

O fluxo bate exatamente com o desenhado no `instructions` do servidor MCP: consultar o CNPJ →
cadastrar → buscar → atualizar. A IA seguiu a sequência sem precisar de correção.

E a empresa hoje está com **2 representantes**, confirmando que o `atualizar_empresa` de 20:16:06
adicionou o segundo sócio — a Receita só devolve um no cadastro inicial.

> Vale notar o contraste com o relatório do Spring: lá o `atualizar_empresa` falhou **4 vezes
> seguidas** com `VALIDACAO`, o que levou à descoberta do bug de atualização parcial. Aqui a mesma
> ferramenta funcionou de primeira — porque desta vez a IA enviou o payload completo. O bug
> continua existindo nos dois backends; ele só não foi acionado.

---

## Operações mais lentas

| Operação | n | média | máx |
|---|---|---|---|
| `GET /api/v1/metricas/resumo` | 1 | 992 ms | 992 ms |
| `MCP consultar_cnpj` | 2 | 798 ms | 863 ms |
| `POST /api/v1/empresas` | 1 | 715 ms | 715 ms |
| `GET /api/v1/empresas/resumo` | 6 | 600 ms | 863 ms |
| `GET /api/v1/cnaes` | 26 | 248 ms | 876 ms |
| `MCP cadastrar_empresa` | 1 | 482 ms | 482 ms |
| `GET /api/v1/empresas/{id}` | 4 | 129 ms | 149 ms |

Duas leituras:

**`/empresas/resumo` continua sendo o gargalo estrutural** — 600 ms de média, seis operações no
Mongo com 1 vCPU. É a primeira chamada da tela de empresas, então o usuário paga isso antes de ver
qualquer coisa. Mesma conclusão do relatório do Spring.

**`GET /api/v1/cnaes` com 26 chamadas** é o autocomplete do formulário. Média de 248 ms está ok,
mas o volume mostra quantas buscas uma única sessão de cadastro dispara.

**`consultar_cnpj` a 798 ms** inclui a ida à Open CNPJ. Continua não sendo possível separar nosso
tempo do tempo da Receita — as chamadas externas seguem sem instrumentação.

---

## Boot e cold start

| | Valor |
|---|---|
| Startup no Fly (1 vCPU, 311 MB) | 9.148 – 12.976 ms |
| "started in" reportado pelo Quarkus | 8.154 ms |
| Cold start real (1ª req. após hibernar) | **18,5 s** |
| Já quente | 0,19 s |

Comparado ao Spring na mesma máquina — 22.875 ms de startup e 30,0 s de cold start — o Quarkus
corta **11,5 segundos** do tempo que um usuário espera ao acordar a máquina. Detalhe em
[`quarkus-vs-spring.md`](quarkus-vs-spring.md).

---

## Problema encontrado na própria métrica

Os registros locais expõem um defeito da instrumentação **da versão Quarkus**:

```
19:31:28  startup=190923ms   ← 3 minutos?
19:29:54  startup= 97393ms
19:29:17  startup= 60039ms
19:28:28  startup= 11565ms
```

A causa: o Quarkus não expõe um "tempo até o contexto ficar pronto" como o
`ApplicationReadyEvent.getTimeTaken()` do Spring. Usei `ManagementFactory.getRuntimeMXBean()
.getUptime()` como aproximação — e em **dev mode com live reload** o processo continua o mesmo
entre recargas, então o uptime cresce indefinidamente e a métrica vira lixo.

Em produção o número é utilizável, mas ainda superestima: 12.976 ms medidos contra 8.154 ms que o
próprio Quarkus reporta. A diferença (~4 s) é o tempo de JVM antes do framework assumir — que na
versão Spring fica separado em `tempoJvmMs`, e aqui foi perdido porque gravei o mesmo valor nos
dois campos.

**Correções possíveis:** capturar o instante do primeiro `StartupEvent` numa referência estática e
medir a partir dali; ou simplesmente não gravar métrica de boot em dev mode.

---

## Comparação com o Spring, operação a operação

Números das mesmas operações nos dois backends, incluindo tráfego local para ter amostra:

| Operação | Spring (n, média) | Quarkus (n, média) |
|---|---|---|
| `GET /cnaes` | 50 · 190 ms | 37 · 221 ms |
| `GET /empresas/resumo` | 10 · 929 ms | 8 · **604 ms** |
| `GET /empresas/{id}` | 6 · 140 ms | 5 · 135 ms |
| `GET /empresas` | 12 · 336 ms | 4 · **187 ms** |
| `MCP buscar_empresa` | 5 · 125 ms | 3 · 160 ms |
| `MCP cadastrar_empresa` | 1 · 568 ms | 1 · **482 ms** |
| `MCP consultar_cnpj` | 1 · 986 ms | 2 · **798 ms** |
| **Geral** | 98 · p50 131 ms · p95 1.001 ms | 79 · p50 156 ms · p95 992 ms |

**Não conclua nada daqui.** Com amostras de 1 a 50 chamadas, essas diferenças são ruído — e ambos
gastam a maior parte do tempo esperando o MongoDB Atlas, que é o mesmo cluster para os dois.

A latência **em regime** é praticamente idêntica entre os frameworks. Onde eles realmente diferem
é no **boot** (2,8×) e na **memória** (20%), medidos em condições controladas.

---

## Ações sugeridas

| # | Ação | Por quê |
|---|---|---|
| 1 | Corrigir a métrica de startup do Quarkus | Hoje é inútil em dev e superestima em produção |
| 2 | Corrigir `atualizar_empresa` (nos dois backends) | O bug de atualização parcial segue aberto |
| 3 | Otimizar `/empresas/resumo` | 600 ms na primeira chamada da tela principal |
| 4 | Instrumentar chamadas externas | Separar nosso tempo do tempo da Receita |
| 5 | Autenticação | Agora são **duas** URLs públicas com escrita aberta |

---

## Limitações

- **51 chamadas** de uso real. Suficiente para validar o fluxo, insuficiente para conclusões de
  performance.
- **Uma sessão, um usuário, uma empresa.** Nada aqui diz respeito a concorrência.
- **Bancos separados** (`mariposa` e `mariposa_quarkus`): os dois backends não competem pelos
  mesmos dados, mas dividem o mesmo cluster Atlas.
- A métrica de startup do Quarkus é imprecisa, como descrito acima.

---

## Como reproduzir

```bash
U=https://mariposa-backend-quarkus.fly.dev
curl -s "$U/api/v1/metricas/resumo?horas=24" | python3 -m json.tool
curl -s "$U/api/v1/metricas/chamadas?horas=24&limite=500" -o chamadas.json
curl -s "$U/api/v1/metricas/inicializacoes?limite=100" -o boots.json
```

Para separar produção de desenvolvimento, filtre por `instancia` — as do Fly têm id de máquina
(`2874de1b95d698`), as locais têm IP.

Ver [`metricas.md`](metricas.md) para como a coleta funciona e
[`analise-metricas-2026-08-16.md`](analise-metricas-2026-08-16.md) para o relatório equivalente do
backend Spring.
