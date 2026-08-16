# Por que Spring?

Este documento existe para responder uma pergunta concreta: **o que o Spring está fazendo por nós
neste projeto, e o que teríamos que escrever à mão sem ele?**

Não é uma lista de "10 motivos para usar Spring". Cada seção aponta para um arquivo real do
`backend/` que você pode abrir agora e comparar com a alternativa.

---

## O número que resume tudo

```
7 dependências declaradas no pom.xml  →  96 jars no classpath  →  jar de 43 MB
```

Você escreveu 7 linhas de `<dependency>`. O Spring resolveu 96 bibliotecas compatíveis entre si,
nas versões certas, e as configurou sozinho. Nenhum `new ObjectMapper()`, nenhum
`MongoClients.create(...)`, nenhum `Tomcat tomcat = new Tomcat()`.

Isso tem nome: **inversão de controle**. Você declara *o que* quer; o framework decide *como*
montar.

---

## 1. Auto-configuração: 71 linhas de YAML no lugar de código

Abra `src/main/resources/application.yml`. São 71 linhas de configuração. Cada bloco ali substitui
código de infraestrutura que alguém teria que escrever e manter.

### Servidor HTTP

```yaml
server:
  port: ${PORT:8080}
  shutdown: graceful
```

Sem Spring: instanciar o Tomcat, registrar o `DispatcherServlet`, configurar o connector, tratar
o encerramento gracioso (esperar as requisições em voo terminarem antes de matar o processo).
Umas 80 linhas de código que você não escreveu.

### Virtual threads

```yaml
spring:
  threads:
    virtual:
      enabled: true
```

**Uma linha.** O Tomcat passa a atender cada requisição numa virtual thread do Java 21, então as
chamadas bloqueantes à Open CNPJ deixam de segurar uma thread de plataforma. Sem Spring, você
trocaria o executor do Tomcat na mão e torceria para nenhuma biblioteca no caminho usar
`synchronized` em bloco longo.

### MongoDB

```yaml
spring:
  data:
    mongodb:
      uri: ${MONGODB_CON_STRING}
      auto-index-creation: true
```

O `auto-index-creation` é o que faz o índice único de `cnpj` existir — aquele que garante que duas
requisições simultâneas não cadastrem o mesmo CNPJ (`EmpresaMongoAdapter.salvar()` traduz o
`DuplicateKeyException` de volta para `EmpresaJaCadastradaException`). Você declarou o índice com
uma anotação em `EmpresaDocument`; o Spring criou no banco.

---

## 2. O ponto mais importante: o Spring fica **fora** do núcleo

Este é o item que mais vale entender, porque contraria o que muita gente faz.

```
                    linhas    arquivos que importam org.springframework
domain/              1.121    0 de 21
application/         1.096    0 de 26
adapter/             2.547   13 de 31
config/                322    7 de 7
```

**2.217 linhas de regra de negócio sem uma única linha de Spring.**

Rode `grep -r org.springframework backend/src/main/java/br/com/mariposa/domain/` — não retorna
nada. E não é por acaso: há um teste ArchUnit (`ArquiteturaHexagonalTest`) que quebra o build se
alguém importar Spring no domínio.

### Por que isso importa na prática

`EmpresaService` não tem `@Service`. Ele é instanciado à mão em `config/ContainerDeCasosDeUso.java`:

```java
@Bean
public EmpresaService empresaService(
        EmpresaRepositoryPort empresaRepository,
        CnaeRepositoryPort cnaeRepository) {
    return new EmpresaService(empresaRepository, cnaeRepository);
}
```

O resultado aparece nos testes. Abra `EmpresaServiceTest.java`:

```java
servico = new EmpresaService(
        new RepositorioEmMemoria.Empresas(),
        new RepositorioEmMemoria.Cnaes(...));
```

Um `new`. Sem `@SpringBootTest`, sem contexto, sem Mongo, sem Docker. **8 testes de caso de uso
rodam em 0,1 segundo.** Um teste equivalente com `@SpringBootTest` levaria 3-5 segundos só para
subir o contexto — e você pagaria isso a cada execução, o dia inteiro.

> **A lição:** use o Spring nas bordas, onde ele resolve problemas de infraestrutura. Mantenha o
> miolo em Java puro. O framework é uma decisão que você deve conseguir revogar.

---

## 3. Um núcleo, dois protocolos

Este projeto expõe as mesmas operações por REST e por MCP. Compare:

```java
// adapter/in/rest/EmpresaController.java
@GetMapping("/{id}")
public EmpresaResponse porId(@PathVariable String id) {
    return EmpresaRestMapper.paraResponse(buscar.porId(id));
}
```

```java
// adapter/in/mcp/EmpresaMcpTools.java
@Tool(name = "buscar_empresa", description = "Busca uma empresa pelo id interno ou pelo CNPJ...")
public McpDtos.EmpresaView buscarEmpresa(String idOuCnpj) {
    return McpViewMapper.paraView(buscar.porId(idOuCnpj));
}
```

Os dois dependem de `BuscarEmpresaUseCase` — a mesma interface. Nenhuma regra é reescrita.

O Spring entra transformando anotação em protocolo: `@GetMapping` vira roteamento HTTP,
desserialização e negociação de conteúdo; `@Tool` vira **JSON Schema publicado no `tools/list`**
do MCP, gerado a partir da assinatura do método.

Você escreveu isto:

```java
@ToolParam(description = "CEP com 8 digitos, com ou sem mascara") String cep
```

E o servidor publica isto, sem você escrever uma linha de schema:

```json
{ "cep": { "type": "string", "description": "CEP com 8 digitos, com ou sem mascara" } }
```

São **11 ferramentas** geradas assim, incluindo objetos aninhados (`endereco`) e arrays de objetos
(`representantes`).

---

## 4. Coisas que você não escreveu

Uma lista do trabalho que o Spring absorveu neste projeto. Vale abrir cada arquivo citado.

| O que | Onde aparece | Sem Spring |
|---|---|---|
| Roteamento e desserialização HTTP | `EmpresaController` | Parsear path, method, headers, JSON na mão |
| Validação de payload | `@NotBlank`, `@Valid` nos DTOs | Um `if` por campo, em todo endpoint |
| Erro → status HTTP num lugar só | `GlobalExceptionHandler` | `try/catch` repetido em cada método |
| Cliente HTTP com timeout | `ClientesHttpConfiguration` | `HttpClient` + timeouts + parsing manual |
| Mapeamento objeto ↔ documento | `EmpresaDocument` | Montar `org.bson.Document` campo a campo |
| Agregações tipadas | `EmpresaMongoAdapter.resumo()` | JSON de pipeline como string |
| Health check | `spring-boot-starter-actuator` | Endpoint próprio checando o Mongo |
| Documentação da API | `springdoc` (Swagger em `/swagger-ui.html`) | Manter um OpenAPI YAML à mão |
| Servidor MCP | `spring-ai-starter-mcp-server-webmvc` | Implementar JSON-RPC, sessões e SSE |
| Reinício ao editar | `spring-boot-devtools` | Parar e subir o processo a cada mudança |

O `GlobalExceptionHandler` merece destaque porque é onde a arquitetura e o framework se encontram
bem:

```java
@ExceptionHandler(EmpresaNaoEncontradaException.class)
public ResponseEntity<ErroResponse> naoEncontrada(...) {
    return responder(e, HttpStatus.NOT_FOUND, req);
}
```

O domínio lança uma exceção de negócio sem saber o que é HTTP. O adapter decide que aquilo é 404.
A mesma exceção, no adapter MCP, vira `isError: true` com a mensagem em texto. **Uma regra, duas
traduções** — e a tradução mora em quem entende do protocolo.

---

## 5. O ecossistema (o motivo real de escolher Spring)

Trocar MongoDB por PostgreSQL neste projeto é: escrever `EmpresaJpaAdapter implements
EmpresaRepositoryPort`, trocar o `@Bean` no `ContainerDeCasosDeUso`, apagar o adapter antigo.
Domínio e casos de uso não mudam — e `EmpresaServiceTest` continua passando sem edição, porque
nunca conheceu o Mongo.

O que faz isso ser rápido é o ecossistema: existe um `spring-boot-starter-data-jpa` pronto,
seguindo as mesmas convenções do `-data-mongodb`. Vale o mesmo para segurança
(`-starter-security`), cache (`-starter-cache`), mensageria (`-starter-amqp`), OAuth, e assim por
diante.

O caso mais concreto aqui é o **MCP**. O protocolo é recente, e mesmo assim existe
`spring-ai-starter-mcp-server-webmvc`. Trocar de SSE para Streamable HTTP foi **uma propriedade**:

```yaml
spring.ai.mcp.server.protocol: STREAMABLE
```

Implementar Streamable HTTP à mão significaria: negociação de conteúdo entre JSON e
`text/event-stream`, gestão de sessão via header `Mcp-Session-Id`, JSON-RPC 2.0, geração de JSON
Schema a partir de reflexão. Semanas de trabalho, para um protocolo que ainda está mudando.

---

## 6. O preço (para você decidir com olhos abertos)

Seria desonesto listar só vantagens.

**Mágica que você não vê.** Quando algo não funciona, a pergunta "por que este bean não foi
criado?" é difícil sem saber onde olhar. O atalho:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--debug
```

Isso imprime o *condition evaluation report*: cada auto-configuração, se foi aplicada e **por
quê**.

**Peso.** 43 MB de jar, 88 jars embutidos, ~4,5s de boot. Para um serviço pequeno em container
que hiberna e acorda (é o caso no Fly), esse cold start se sente. Alternativas: Quarkus e Micronaut
fazem mais trabalho em tempo de compilação e sobem em milissegundos; GraalVM native image resolve
para Spring também, ao custo de um build bem mais lento.

**Curva de aprendizado.** Spring tem muitos jeitos de fazer a mesma coisa, e boa parte da
documentação na internet está desatualizada — `RestTemplate` no lugar de `RestClient`, XML no lugar
de anotação, `WebSecurityConfigurerAdapter` que nem existe mais. Prefira a documentação oficial
com a versão explícita.

**Acoplamento, se você deixar.** É o risco que a arquitetura hexagonal aqui neutraliza de
propósito. `@Autowired` espalhado em regra de negócio é o caminho para um sistema que não roda
fora do Spring — e é exatamente isso que os testes ArchUnit impedem.

---

## Resumo

| Camada | Papel do Spring |
|---|---|
| `domain/` | **Nenhum.** Java puro, testável com `new` |
| `application/` | **Nenhum.** Orquestra o domínio, fala só com interfaces |
| `adapter/` | Traduz protocolos: HTTP, MCP, MongoDB, chamadas externas |
| `config/` | Monta o grafo de objetos e liga as pontas |

A frase para levar: **o Spring é excelente nas bordas e perigoso no miolo.** Ele resolve
infraestrutura melhor do que você resolveria sozinho — e é justamente por isso que vale mantê-lo
longe daquilo que só você sabe: as regras do seu negócio.

---

## Para explorar no código

```bash
# O domínio realmente não conhece Spring?
grep -r "org.springframework" backend/src/main/java/br/com/mariposa/domain/ ; echo "vazio = correto"

# Testes de caso de uso rodando sem contexto do Spring
cd backend && mvn test -Dtest=EmpresaServiceTest

# As regras que impedem o Spring de invadir o núcleo
cat backend/src/test/java/br/com/mariposa/architecture/ArquiteturaHexagonalTest.java

# O que o Boot auto-configurou e por quê
cd backend && mvn spring-boot:run -Dspring-boot.run.arguments=--debug
```

Leituras relacionadas: [`arquitetura.md`](arquitetura.md) para o desenho completo,
[`mcp.md`](mcp.md) para o servidor MCP.
