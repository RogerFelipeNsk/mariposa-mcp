# Servidor MCP

O backend publica um servidor **MCP (Model Context Protocol)** em **Streamable HTTP** no endpoint
`/mcp`, no mesmo processo da API REST.

Streamable HTTP é o transporte da especificação atual (`2025-06-18`): um único endpoint que aceita
`POST` com JSON-RPC e responde em `application/json` ou `text/event-stream`, conforme o `Accept`
da requisição. É o sucessor do transporte HTTP+SSE de dois endpoints.

---

## Configuração

```yaml
spring:
  ai:
    mcp:
      server:
        protocol: STREAMABLE        # SSE seria o transporte legado
        streamable-http:
          mcp-endpoint: /mcp
        type: sync
        name: mariposa-empresas
        version: 0.1.0
        instructions: >
          ...fluxo recomendado ensinado ao modelo...
```

---

## Conectando

**Claude Code:**

```bash
claude mcp add --transport http mariposa http://localhost:8080/mcp
```

**Clientes com arquivo de configuração:**

```json
{
  "mcpServers": {
    "mariposa": {
      "type": "http",
      "url": "http://localhost:8080/mcp"
    }
  }
}
```

**Conferindo pelo terminal:**

```bash
make mcp-tools
```

---

## Handshake manual

```bash
# 1) initialize -- guarde o header Mcp-Session-Id da resposta
curl -i -X POST http://localhost:8080/mcp \
  -H 'Content-Type: application/json' \
  -H 'Accept: application/json, text/event-stream' \
  -d '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{
        "protocolVersion":"2025-06-18","capabilities":{},
        "clientInfo":{"name":"curl","version":"1.0"}}}'

# 2) notifications/initialized  -> 202 Accepted
curl -X POST http://localhost:8080/mcp \
  -H 'Content-Type: application/json' \
  -H 'Accept: application/json, text/event-stream' \
  -H 'Mcp-Session-Id: <SESSION_ID>' \
  -d '{"jsonrpc":"2.0","method":"notifications/initialized"}'

# 3) tools/list  (resposta em SSE: as linhas úteis começam com "data:")
curl -X POST http://localhost:8080/mcp \
  -H 'Content-Type: application/json' \
  -H 'Accept: application/json, text/event-stream' \
  -H 'Mcp-Session-Id: <SESSION_ID>' \
  -d '{"jsonrpc":"2.0","id":2,"method":"tools/list"}'
```

Resposta do `initialize`:

```json
{
  "jsonrpc": "2.0", "id": 1,
  "result": {
    "protocolVersion": "2025-06-18",
    "capabilities": { "logging": {}, "tools": { "listChanged": true } },
    "serverInfo": { "name": "mariposa-empresas", "version": "0.1.0" },
    "instructions": "Servidor de cadastro de empresas brasileiras. Fluxo recomendado..."
  }
}
```

---

## Ferramentas

### Leitura

| Ferramenta | Parâmetros |
|---|---|
| `listar_empresas` | `termo?`, `status?`, `uf?`, `cnae?`, `pagina?`, `tamanho?` |
| `buscar_empresa` | `idOuCnpj` — aceita UUID interno **ou** CNPJ, com ou sem máscara |
| `resumo_empresas` | — |
| `buscar_cnaes` | `termo`, `limite?` |
| `consultar_cnpj` | `cnpj` |

### Escrita

| Ferramenta | Parâmetros |
|---|---|
| `cadastrar_empresa` | `cnpj`, `razaoSocial`, `endereco`, `cnaePrincipal`, `representantes` + opcionais |
| `atualizar_empresa` | `empresaId`, `razaoSocial` + opcionais |
| `ativar_empresa` / `desativar_empresa` | `empresaId` |
| `remover_empresa` | `empresaId` — **irreversível** |
| `sincronizar_cnaes` | `origem?` (`arquivo` \| `api`) |

### Chamando uma ferramenta

```bash
curl -X POST http://localhost:8080/mcp \
  -H 'Content-Type: application/json' \
  -H 'Accept: application/json, text/event-stream' \
  -H 'Mcp-Session-Id: <SESSION_ID>' \
  -d '{"jsonrpc":"2.0","id":3,"method":"tools/call","params":{
        "name":"buscar_cnaes",
        "arguments":{"termo":"consultoria em tecnologia","limite":3}}}'
```

```json
{
  "isError": false,
  "content": [
    { "type": "text", "text": "[{\"codigo\":\"6204000\",\"descricao\":\"Consultoria em tecnologia da informação\"}]" }
  ]
}
```

### Schema gerado

O Spring AI deriva o JSON Schema das assinaturas dos métodos `@Tool`. Um trecho de
`cadastrar_empresa`:

```json
{
  "type": "object",
  "required": ["cnpj", "razaoSocial", "endereco", "cnaePrincipal", "representantes"],
  "properties": {
    "cnpj": { "type": "string", "description": "CNPJ com 14 digitos, com ou sem mascara" },
    "endereco": {
      "type": "object",
      "properties": {
        "cep": { "type": "string", "description": "CEP com 8 digitos, com ou sem mascara" },
        "uf":  { "type": "string", "description": "Sigla da UF, 2 letras" }
      }
    },
    "representantes": {
      "type": "array",
      "items": {
        "type": "object",
        "properties": {
          "cpf": { "type": "string", "description": "CPF com 11 digitos... A Receita devolve mascarado: peca ao usuario" }
        }
      }
    }
  }
}
```

As descrições de `@Tool` e `@ToolParam` **são interface pública** — o modelo só enxerga isso.
Escreva-as pensando em quem vai chamar a ferramenta sem ler o código.

---

## O fluxo que o modelo segue

O `instructions` publicado no `initialize` ensina a sequência:

1. **`consultar_cnpj`** — traz razão social, endereço e CNAEs da Receita, mais a lista de
   pendências;
2. **perguntar ao usuário** o CPF e o telefone do representante — a Receita devolve o CPF
   mascarado (`***763352**`), então a IA não tem como inventar;
3. **`buscar_cnaes`** se precisar escolher uma atividade — nunca inventar um código;
4. **`cadastrar_empresa`** com os dados completos.

Para desligar uma empresa, `desativar_empresa`; `remover_empresa` é irreversível e a própria
descrição instrui o modelo a confirmar antes.

---

## Erros

Falhas de negócio voltam como `isError: true` com a mensagem do domínio:

```json
{
  "isError": true,
  "content": [
    { "type": "text", "text": "Ja existe uma empresa cadastrada com o CNPJ 11.222.333/0001-81" }
  ]
}
```

O modelo lê a mensagem, entende o que houve e corrige o rumo — por isso as mensagens de
`DomainException` são escritas em português e explicam a causa.

---

## Privacidade

`McpViewMapper` **mascara o CPF** dos representantes na saída (`***.456.789-**`). O modelo não
precisa do número completo para conversar sobre a empresa; ele só precisa dele na **entrada**, ao
cadastrar.

---

## Como a paridade REST/MCP é mantida

`EmpresaMcpTools` e `EmpresaController` são irmãos gêmeos: consomem as **mesmas portas de
entrada**, só muda o protocolo.

```java
// adapter/in/rest/EmpresaController.java
public EmpresaResponse porId(@PathVariable String id) {
    return EmpresaRestMapper.paraResponse(buscar.porId(id));
}

// adapter/in/mcp/EmpresaMcpTools.java
@Tool(name = "buscar_empresa", description = "...")
public McpDtos.EmpresaView buscarEmpresa(String idOuCnpj) {
    return McpViewMapper.paraView(Cnpj.ehValido(idOuCnpj)
        ? buscar.porCnpj(idOuCnpj)
        : buscar.porId(idOuCnpj));
}
```

Nenhuma regra é reescrita. Se existisse regra duplicada, as duas versões divergiriam com o tempo.

**Ao adicionar uma operação, exponha nos dois adapters.** É a única disciplina manual que a
arquitetura não consegue impor sozinha.
