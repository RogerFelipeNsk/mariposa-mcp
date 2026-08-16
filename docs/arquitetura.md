# Arquitetura

Documento de referência para quem vai mexer no código. O README dá a visão geral; aqui está o
detalhe de cada camada e o raciocínio por trás delas.

---

## O problema que a arquitetura resolve

Este backend tem **dois consumidores muito diferentes**: um frontend React e um modelo de
linguagem via MCP. Sem uma fronteira clara, a regra "toda empresa precisa de pelo menos um
representante" acabaria escrita três vezes — no controller, na ferramenta MCP e no formulário — e
as três divergiriam na primeira mudança.

A arquitetura hexagonal resolve isso colocando a regra em **um lugar só** e transformando
protocolo em detalhe periférico.

---

## As quatro camadas

```
        ┌──────────── adapters de entrada ────────────┐
        │   REST (/api/v1)          MCP (/mcp)        │
        └───────────────────┬─────────────────────────┘
                            │ portas de entrada (interfaces)
        ┌───────────────────▼─────────────────────────┐
        │              APLICAÇÃO                      │
        │   EmpresaService · CnaeService ·            │
        │   ConsultaCnpjService                       │
        │        ┌──────────────────────┐             │
        │        │      DOMÍNIO         │             │
        │        │  Empresa, Cnae, VOs  │             │
        │        └──────────────────────┘             │
        └───────────────────┬─────────────────────────┘
                            │ portas de saída (interfaces)
        ┌───────────────────▼─────────────────────────┐
        │  MongoDB   ·   Open CNPJ   ·   Lista CNAE   │
        └─────────── adapters de saída ───────────────┘
```

**As setas apontam sempre para dentro.** Os adapters dependem da aplicação; a aplicação depende do
domínio; o domínio não depende de ninguém. As portas de saída são interfaces **declaradas pela
aplicação** e implementadas pelos adapters — é a inversão de dependência que permite ao núcleo
"usar" o Mongo sem conhecê-lo.

### Domínio (`domain/`)

Java puro. Nenhum import de Spring, Jackson, JPA ou Swagger — e há um teste ArchUnit que garante
isso.

- **Value Objects** (`Cnpj`, `Cpf`, `Cep`, `Telefone`, `Email`) — validam no construtor. Depois de
  criado, um `Cnpj` é válido, e o resto do sistema nunca precisa checar de novo.
- **Agregado** (`Empresa`) — as regras moram nele. Construtor privado + `Builder`, porque com 17
  campos um construtor posicional seria ilegível e frágil.
- **Exceções** (`DomainException` e filhas) — cada uma expõe um `codigo()` estável. O domínio
  sinaliza que uma regra foi violada; **traduzir isso para HTTP ou JSON-RPC é trabalho do
  adapter**.

### Aplicação (`application/`)

Orquestra o domínio. Também sem Spring.

- **`port/in`** — o que o sistema faz. Um caso de uso por interface.
- **`port/in/command`** — objetos de intenção. Recebem tipos primitivos (o adapter não deveria
  precisar construir um `Cnpj`) e convertem para o domínio em `paraDominio()`.
- **`port/out`** — o que o sistema precisa. Assinaturas em tipos de domínio.
- **`query/`** — modelos de leitura: `FiltroEmpresas`, `PaginaEmpresas`, `ResumoEmpresas`. São
  objetos de aplicação, não de domínio: descrevem uma consulta, não uma regra.
- **`service/`** — as implementações. Java puro, instanciadas por `ContainerDeCasosDeUso`.

### Adapters (`adapter/`)

Onde o framework vive.

**Entrada:** `in/rest` (controllers, DTOs anotados com Bean Validation, `GlobalExceptionHandler`)
e `in/mcp` (métodos `@Tool`, DTOs anotados para o JSON Schema).

**Saída:** `out/persistence/mongo` (documentos, mappers, `MongoTemplate`), `out/http/*` (clientes
`RestClient` + higienização) e `out/seed` (leitor do snapshot).

### Configuração (`config/`)

O container. É a única camada que enxerga todas as outras — é o trabalho dela.

---

## Por que o modelo de persistência é separado do domínio

`Empresa` (domínio) e `EmpresaDocument` (Mongo) são classes diferentes, ligadas por
`EmpresaDocumentMapper`. Isso custa um mapper.

O que compra: uma decisão de modelagem do banco — renomear um campo, mudar um tipo, achatar uma
lista, criar um índice — não vaza para as regras de negócio. Schema e domínio evoluem em ritmos
diferentes.

O mesmo vale para os DTOs de entrada e saída. `OpenCnpjResponse` espelha fielmente a bagunça da
API externa (snake_case, `"0000-00-00"`, `"20000,00"`) e essa bagunça **morre dentro do adapter**.
Da porta para dentro só circula `DadosEmpresaReceita`, já com tipos de domínio.

---

## O fluxo completo de um cadastro

```
POST /api/v1/empresas
  │
  ├─ EmpresaController                   Bean Validation no payload
  │    └─ CadastrarEmpresaRequest.paraCommand()
  │
  ├─ CadastrarEmpresaUseCase (porta)
  │    └─ EmpresaService.executar(comando)
  │         ├─ Cnpj.de(...)                       valida dígitos verificadores
  │         ├─ empresas.existePorCnpj(cnpj)       → 409 se duplicado
  │         ├─ resolverAtividades(...)            lê o catálogo LOCAL de CNAEs
  │         │    └─ código ausente → 422
  │         ├─ converterRepresentantes(...)       promove o primeiro a principal
  │         └─ Empresa.builder()...build()        valida TODAS as invariantes
  │
  ├─ EmpresaRepositoryPort (porta)
  │    └─ EmpresaMongoAdapter.salvar()
  │         └─ DuplicateKeyException → EmpresaJaCadastradaException
  │
  └─ 201 Created + EmpresaResponse
```

Chamada pelo MCP, a única coisa que muda são a primeira e a última linhas.

Repare que a duplicidade de CNPJ é checada **duas vezes**: uma no serviço (mensagem clara) e outra
pelo índice único do Mongo (corrida entre duas requisições simultâneas). A segunda é traduzida de
volta para a exceção de domínio dentro do adapter.

---

## Onde cada validação acontece

| Camada | O que valida | Por quê |
|---|---|---|
| Zod (frontend) | Formato e dígitos verificadores | Feedback instantâneo, sem ida ao servidor |
| Bean Validation (DTO) | Campos obrigatórios, formatos | Rejeita payload malformado antes de tocar no domínio |
| Value Objects | CNPJ, CPF, CEP, telefone, e-mail | Torna impossível existir um valor inválido |
| Agregado | Invariantes entre campos | Regras que envolvem mais de um campo |
| Índice do Mongo | Unicidade de CNPJ | Última linha de defesa contra corrida |

Parece redundante e é de propósito: cada camada protege de uma classe diferente de erro. **A fonte
da verdade é o domínio** — as outras existem para UX ou para o caso extremo.

---

## O container de DI

`ContainerDeCasosDeUso` instancia os serviços à mão:

```java
@Bean
public EmpresaService empresaService(
        EmpresaRepositoryPort empresaRepository,
        CnaeRepositoryPort cnaeRepository) {
    return new EmpresaService(empresaRepository, cnaeRepository);
}
```

O Spring injeta os adapters (que **são** beans, via `@Repository` / `@Component`) e recebe de
volta um objeto que ele mesmo não sabe construir.

`EmpresaService` implementa sete portas de entrada. Registrado como um bean só, o Spring resolve
cada ponto de injeção pela interface que o adapter pediu — `EmpresaController` pede sete
interfaces e recebe sete referências ao mesmo objeto.

---

## As regras do ArchUnit

Em `backend/src/test/java/br/com/mariposa/architecture/`. Oito regras que rodam a cada `make test`:

| Regra | O que impede |
|---|---|
| Direção das dependências entre camadas | Domínio importar adapter |
| Domínio sem Spring/Jackson/JPA/Swagger | `@Autowired` ou `@JsonProperty` no núcleo |
| Domínio sem aplicação nem adapters | Dependência apontando para fora |
| Aplicação sem adapters | Serviço importando `EmpresaMongoAdapter` |
| Serviços sem anotação do Spring | Voltar ao `@Service` por descuido |
| Adapter de entrada não fala com o de saída | Controller indo direto ao banco |
| Portas são interfaces | Porta virar classe concreta |
| `*Document` preso ao seu adapter | Modelo de persistência vazando |

Sem elas, a arquitetura seria só um diagrama neste arquivo.

---

## Modelo de dados no MongoDB

### `empresas`

```js
{
  _id: "d8275f6c-8184-4d74-8710-81cd01377ad3",   // UUID gerado no domínio
  cnpj: "53291228000144",                        // índice ÚNICO
  razaoSocial: "SOLICITI ... LTDA",              // índice
  nomeFantasia: "SOLICITI",
  situacaoCadastral: "ATIVA",                    // Receita Federal
  status: "ATIVA",                               // nossa plataforma — índice
  porte: "ME",
  capitalSocial: Decimal128("20000.00"),
  endereco: { logradouro, numero, bairro, cep, municipio, uf, ... },
  atividades:    [ { codigo, descricao, principal } ],
  representantes:[ { nomeCompleto, cpf, telefoneDdd, telefoneNumero, ... } ],
  criadoEm: ISODate(...),                        // índice
  atualizadoEm: ISODate(...)
}
```

Endereço, atividades e representantes são **embutidos**, não referenciados: pertencem ao agregado
e sempre são lidos junto com ele. Uma empresa cabe folgada no limite de 16 MB do documento.

Note os dois campos de status. `situacaoCadastral` é o que a Receita diz; `status` é o que nós
dizemos. Uma empresa pode estar ativa na Receita e desativada na nossa plataforma.

### `cnaes`

```js
{
  _id: "6202300",        // o próprio código é a chave: naturalmente único
  descricao: "Desenvolvimento e licenciamento de programas de computador customizáveis",
  busca: "desenvolvimento e licenciamento de programas de computador customizaveis"  // índice
}
```

O campo `busca` guarda a descrição em minúsculas e sem acentos. É o que permite `acucar` encontrar
"Fabricação de açúcar" sem depender de collation.

A sincronização usa `bulkOps` com upsert: rodar duas vezes não duplica nada e não deixa o catálogo
vazio entre uma escrita e outra.

---

## Decisões que ficaram para depois

Registradas aqui para que a próxima pessoa saiba que foram **escolhas**, não esquecimentos:

- **Sem CQRS completo.** As consultas passam pelas mesmas portas dos comandos. `ResumoEmpresas` já
  é um modelo de leitura com agregação própria; se as telas de leitura crescerem, a separação
  formal vale a pena.
- **Sem eventos de domínio.** Não há nada para reagir a "empresa cadastrada" ainda. Quando houver,
  o agregado acumula os eventos e o serviço os publica após salvar.
- **Sem transações.** Cada operação toca um agregado só, e uma escrita de documento no Mongo é
  atômica. Transações multi-documento entram quando houver um segundo agregado envolvido.
- **`skip/limit` na paginação.** Simples e adequado à escala atual; degrada em coleções grandes. A
  migração natural é paginação por cursor.
