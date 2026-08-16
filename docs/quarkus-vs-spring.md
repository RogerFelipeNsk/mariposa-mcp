# Quarkus vs Spring Boot — a mesma API, dois frameworks

O mesmo backend, implementado duas vezes: `backend/` em Spring Boot 3.5 e
`backend-quarkus/` em Quarkus 3.38. Mesmas rotas, mesmos DTOs, mesmas 13 ferramentas MCP, mesmo
MongoDB, mesmos 57 testes.

Diferente da comparação com o projeto antigo, **aqui a comparação é justa**: mesmo escopo, mesmo
domínio, mesma máquina, escritos com dias de diferença pela mesma pessoa.

---

## O resultado que mais importa

O núcleo migrou **sem uma única linha alterada**.

```
domain/       24 arquivos · 1.265 linhas   →  idêntico (diff vazio)
application/  32 arquivos · 1.347 linhas   →  idêntico (diff vazio)
```

E não é só "compila nos dois": os 56 arquivos compilam com **`javac` puro**, sem nenhuma
dependência no classpath.

```bash
javac -d /tmp/core $(find backend-quarkus/src/main/java -name "*.java")   # exit 0
```

Os testes de domínio e de caso de uso também foram copiados byte a byte — inclusive
`EmpresaServiceTest`, que instancia o serviço com `new` e fakes em memória. Passam nos dois
projetos sem edição.

Dois mappers grandes (`EmpresaRestMapper`, `McpViewMapper`) também ficaram idênticos, porque são
Java puro operando sobre tipos de domínio.

**Isso é o retorno concreto de ter mantido o framework fora do núcleo.** Trocar Spring por Quarkus
custou reescrever adapters e configuração — 40% do código — e zero do que importa.

---

## Números

Medições feitas na mesma máquina (10 vCPU, macOS), com os jars de produção, JVM limitada a
`-Xmx256m`, 3 execuções cada.

| | Spring Boot | Quarkus |
|---|---|---|
| Código total | 6.484 linhas | **6.014 linhas** |
| — domain + application | 2.612 (idêntico) | 2.612 (idêntico) |
| — adapter | 3.353 | **3.175** |
| — config | 519 | **227** |
| Testes | 57 | 57 |
| Boot (framework reporta) | 4,86 / 4,92 / 5,06 s | **4,63 / 4,68** / 6,47 s |
| Boot até responder | 5,4 – 6,5 s | 5,7 – 7,6 s |
| Memória residente (RSS) | 252 MB | **200 MB** |
| Artefato | **43 MB** (jar único) | 52 MB (`quarkus-app/`, 167 jars) |
| Build de produção | ~12 s | ~7 s |

### O boot depende de quantas CPUs você tem

Aqui está a lição mais interessante do experimento, e ela só apareceu porque medimos nos **dois
ambientes**.

**Na máquina de desenvolvimento (10 vCPU), empataram:**

| | Spring | Quarkus |
|---|---|---|
| Boot local | 4,86 / 4,92 / 5,06 s | 4,63 / 4,68 / 6,47 s |

Nesse cenário a maior parte do tempo é conectar no MongoDB Atlas — 3-4 s para os dois, e nenhum
framework acelera viagem de rede.

**No Fly (1 vCPU, 311 MB), a diferença é enorme:**

| | Spring | Quarkus |
|---|---|---|
| Startup reportado pelo framework | 22.875 ms | **8.154 ms** |
| Cold start real (1ª requisição após hibernar) | 30,0 s | **18,5 s** |
| Já quente | 0,24 s | 0,19 s |

**2,8× mais rápido no startup do framework, 38% no cold start ponta a ponta.**

O motivo: o trabalho de boot do Spring — escanear classpath, avaliar auto-configurações, criar
beans — é intenso em CPU e **paralelizável**. Com 10 núcleos isso some; com 1 núcleo, aparece
inteiro. O Quarkus faz essa parte em tempo de compilação, então não paga nada em runtime.

> **Correção importante:** numa versão anterior deste documento eu escrevi que o cold start de 30 s
> no Fly "não seria resolvido trocando de framework". **Estava errado.** A conclusão vinha só da
> medição local, onde os dois empatam. Medido no Fly, trocar para Quarkus corta 11,5 segundos.
>
> A lição vale além deste caso: **medir em hardware diferente do de produção pode inverter a
> conclusão.**

Native image (GraalVM) reduziria ainda mais, e não foi testado aqui.

### Memória, sim

200 MB contra 252 MB — cerca de **20% menos**, consistente entre boot e sob carga. Numa máquina de
512 MB no Fly, isso é folga real.

### O artefato é maior — em todas as medidas

Contra a expectativa comum, o Quarkus é **maior em disco** nos três níveis:

| | Spring | Quarkus |
|---|---|---|
| Imagem Docker (build local, mesmo `Dockerfile` base) | **297 MB** | 317 MB |
| Artefato de build | **42,7 MB** (jar único) | 52,2 MB (`quarkus-app/`) |
| Só o código da aplicação | **218 KB** | 244 KB |

O `quarkus-app/` se divide em `lib/` (49,5 MB, as dependências), `quarkus/` (2,5 MB, os metadados
gerados em tempo de build) e `app/` (244 KB, o nosso código). O `quarkus-run.jar` tem **701 bytes**
— é só um manifesto apontando para o resto.

Essa separação é proposital: em Docker, as dependências viram uma camada estável que quase nunca
invalida o cache, e só o `app/` muda a cada build. O `Dockerfile` da versão Quarkus aproveita isso
copiando `lib/` primeiro. Custa alguns MB e paga em tempo de build incremental.

Quem quiser artefato pequeno de verdade precisa de **native image** — que troca o JRE inteiro por
um binário, e não foi testado aqui.

---

## O que mudou no código

### Configuração ficou menor (519 → 227 linhas)

A maior economia. No Spring, três coisas exigiam classe de configuração; no Quarkus, viram
configuração declarativa:

| | Spring | Quarkus |
|---|---|---|
| Clientes HTTP | `ClientesHttpConfiguration` monta cada `RestClient` no código | interface `@RegisterRestClient` + `quarkus.rest-client.<chave>` no YAML |
| CORS | `WebConfiguration implements WebMvcConfigurer` | `quarkus.http.cors` no YAML |
| OpenAPI | `OpenApiConfiguration` com bean `OpenAPI` | `quarkus.swagger-ui` no YAML |
| Boot/seed | `CnaeSeedRunner` + `MetricaInicializacaoRunner` | um `Inicializacao` observando `StartupEvent` |

O container de DI, esse, ficou igual: `@Bean` virou `@Produces`, `@Configuration` virou
`@ApplicationScoped`, e os serviços continuam instanciados à mão.

### Persistência ficou maior

Aqui o Spring ganha claramente. Spring Data mapeia objeto ↔ documento a partir de anotações; com o
driver puro do Mongo, escrevi `DocumentoEmpresa` — **180 linhas** de conversão campo a campo que o
Spring Data dava de graça.

```java
// Quarkus: explícito
static Document deDominio(Empresa e) {
    return new Document("_id", e.id().valor())
            .append("cnpj", e.cnpj().valor())
            .append("capitalSocial", new Decimal128(e.capitalSocial()))
            // ... mais 15 campos
}
```

Ganha-se transparência — o formato gravado está todo visível num arquivo — e perde-se produtividade.
Os índices também passam a ser explícitos: o `auto-index-creation` do Spring virou `createIndex()`
no `StartupEvent`.

> Existe o `quarkus-mongodb-panache`, que aproximaria os dois. Escolhi o driver puro de propósito,
> para a diferença aparecer.

### Métricas do MCP: decorador vs interceptor

Os dois precisam medir a ferramenta **pelo nome** — senão toda chamada MCP vira um único
`POST /mcp`. As soluções idiomáticas são diferentes:

```java
// Spring: decorar cada ToolCallback (2 classes, ~90 linhas)
ToolCallback[] instrumentadas = Arrays.stream(original.getToolCallbacks())
        .map(cb -> new ToolCallbackComMetricas(cb, registrar, instancia))
        .toArray(ToolCallback[]::new);

// Quarkus: um interceptor CDI (1 classe, ~60 linhas)
@Medido @Interceptor
public class MetricaMcpInterceptor {
    @AroundInvoke Object medir(InvocationContext ctx) { ... }
}
```

O interceptor CDI é mais direto e o nome da ferramenta sai da própria anotação `@Tool` do método
invocado. Ponto para o Quarkus.

### Erros de negócio no MCP

Diferença de comportamento que só apareceu testando. Um `EmpresaNaoEncontradaException` lançado
dentro de uma ferramenta:

| | Resultado |
|---|---|
| Spring AI | `isError: true` + mensagem, **por padrão** |
| Quarkus MCP | erro JSON-RPC genérico `"Internal error"` — a mensagem se perde |

O modelo precisa da mensagem para saber o que fazer. A correção no Quarkus é explícita:

```java
@WrapBusinessError(DomainException.class)
public class EmpresaMcpTools { ... }
```

Aí volta como `isError: true` — mas com o nome da classe da exceção grudado na frente
(`br.com.mariposa.domain.exception.EmpresaNaoEncontradaException: Empresa nao encontrada: ...`),
enquanto o Spring AI devolve só a mensagem. Cosmético, mas o Spring sai melhor no padrão.

### Tratamento de erro HTTP

Spring: um `@RestControllerAdvice` com um método por exceção.
Quarkus: `ExceptionMapper<T>` tipados, um por hierarquia. Cobri tudo com três (`DomainException`,
`ConstraintViolationException`, `RuntimeException`), então ficou mais curto — mas o modelo é menos
flexível quando se quer variar status dentro da mesma hierarquia.

### Dev mode

Ponto claro para o Quarkus: `quarkus:dev` já traz live reload de verdade, sem dependência extra e
sem watcher externo. No Spring precisei do `spring-boot-devtools` **mais** um loop de `mvn compile`
no Makefile, porque o DevTools observa `target/classes` e não `src/`.

---

## Três coisas que descobri errando

**1. Achei que o CDI precisava de um produtor por porta.** Escrevi uma classe `PortasDeEntrada`
expondo cada uma das doze portas separadamente, com um comentário explicando que o CDI só considera
o tipo declarado no retorno. O build reprovou com `Ambiguous dependencies` e o log mostrou
`types=[ConsultarCnpjUseCase, ConsultaCnpjService, Object]` — o produtor **já** expõe toda a
hierarquia, igual ao Spring. Apaguei a classe inteira.

**2. `defaultValue = ""` não funciona no SmallRye.** Ele converte string vazia para `null` e depois
reclama que a propriedade é obrigatória:

```
SRCFG00040: The config property mariposa.ambiente is defined as the empty String ("")
which the following Converter considered to be null
```

O `${VAR:}` do Spring resolve para `""` sem drama. No Quarkus, a forma correta é `Optional<String>`.

**3. `Response.Status` não tem 422.** `Response.Status.fromStatusCode(422)` devolve `null`, e o
`Map.of` do meu mapeamento explodiu no init estático — resultando em 500 para *qualquer* erro de
domínio. Troquei o mapa para `Integer`.

---

## Paridade verificada

Tudo abaixo foi testado nos dois, com os mesmos comandos:

| Verificação | Spring | Quarkus |
|---|---|---|
| `GET /api/v1/cnaes/total` | 1.359 | 1.359 |
| Busca sem acento (`acucar` → açúcar) | ✅ | ✅ |
| `POST /empresas` | 201 | 201 |
| CNPJ duplicado | 409 | 409 |
| CNAE fora do catálogo | 422 | 422 |
| Empresa inexistente | 404 | 404 |
| Payload vazio | 400 + erros por campo | 400 + erros por campo |
| Ativar / desativar / remover | 200 / 200 / 204 | 200 / 200 / 204 |
| Resumo com agregação (`$toDecimal`) | capital 20000 | capital 20000 |
| Consulta CNPJ na Receita | ✅ com pendências | ✅ com pendências |
| MCP `initialize` + `Mcp-Session-Id` | ✅ `2025-06-18` | ✅ `2025-06-18` |
| MCP `tools/list` | 13 ferramentas | 13 ferramentas |
| Schema aninhado (`endereco`, `representantes`) | ✅ | ✅ |
| Métricas REST + MCP com nome da operação | ✅ | ✅ |
| Testes | 57 | 57 |

O seed de CNAEs roda igual nos dois: 1.359 na primeira vez, `JA_POVOADO` depois.

---

## Quando escolher cada um

**Spring Boot**, se:
- a produtividade de Spring Data compensa (persistência é boa parte do sistema);
- o ecossistema pesa — há starter pronto para praticamente tudo;
- a equipe já conhece, e essa é uma razão legítima;
- você quer o comportamento mais "pronto" no MCP (erros de negócio já viram `isError`).

**Quarkus**, se:
- memória importa (20% menos aqui, e bem mais com native image);
- você vai usar **GraalVM native** — é onde o modelo dele realmente brilha, e o único caminho para
  boot em milissegundos;
- dev mode com live reload nativo é valioso no dia a dia;
- configuração declarativa em vez de classes de configuração agrada ao time.

**O que este experimento não mede:** native image, comportamento sob concorrência real, e
maturidade da extensão MCP — a do Quarkus está em `2.0.0.CR2`, ou seja, release candidate, enquanto
o Spring AI 1.1.8 é GA.

---

## Como reproduzir

```bash
make build          # empacota os dois
make comparar       # mede boot e memória lado a lado
make test           # 57 testes em cada

make back           # Spring  em :8080
make back-quarkus   # Quarkus em :8081
```

### Ambientes publicados

Os dois estão no ar, lado a lado, na mesma região (`gru`), mesma máquina (`shared-cpu-1x`, 512 MB)
e mesmo cluster MongoDB — em bancos separados:

| | URL | Banco |
|---|---|---|
| Spring | https://mariposa-backend.fly.dev | `mariposa` |
| Quarkus | https://mariposa-backend-quarkus.fly.dev | `mariposa_quarkus` |

Endpoints equivalentes:

| | Spring | Quarkus |
|---|---|---|
| Health | `/actuator/health` | `/q/health` |
| API | `/api/v1` | `/api/v1` |
| MCP | `/mcp` | `/mcp` |
| Swagger | `/swagger-ui.html` | `/swagger-ui` |

Detalhe a favor do Quarkus: o `/q/health` já inclui um check real de conexão com o MongoDB, sem
configuração nenhuma — a extensão registra sozinha.

```bash
claude mcp add --transport http mariposa-quarkus https://mariposa-backend-quarkus.fly.dev/mcp
```
