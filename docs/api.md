# API REST

Base: `/api/v1` · Documentação interativa: `/swagger-ui.html` · OpenAPI: `/v3/api-docs`

Todos os exemplos usam `http://localhost:8080`.

---

## Empresas

### Listar

```http
GET /api/v1/empresas?termo=soliciti&status=ATIVA&uf=SC&pagina=0&tamanho=10
```

| Parâmetro | Padrão | Descrição |
|---|---|---|
| `termo` | — | Busca em razão social, nome fantasia e CNPJ |
| `status` | — | `ATIVA` ou `INATIVA` |
| `uf` | — | Sigla da UF |
| `cnae` | — | Código CNAE presente nas atividades |
| `pagina` | `0` | Índice base zero |
| `tamanho` | `20` | Máximo 200 |
| `ordenarPor` | `criadoEm` | `razaoSocial`, `nomeFantasia`, `cnpj`, `criadoEm`, `atualizadoEm`, `status` |
| `ascendente` | `false` | Direção |

> `ordenarPor` é validado contra uma lista fechada no adapter — não dá para ordenar por campo
> arbitrário vindo da query string.

```json
{
  "conteudo": [
    {
      "id": "d8275f6c-8184-4d74-8710-81cd01377ad3",
      "cnpj": "53291228000144",
      "cnpjFormatado": "53.291.228/0001-44",
      "razaoSocial": "SOLICITI - SOLUCOES INTELIGENTE EM LICITACOES LTDA",
      "nomeFantasia": "SOLICITI",
      "status": "ATIVA",
      "situacaoCadastral": "ATIVA",
      "municipio": "Indaial",
      "uf": "SC",
      "cnaePrincipal": "6202-3/00",
      "cnaePrincipalDescricao": "Desenvolvimento e licenciamento de programas de computador customizáveis",
      "representantePrincipal": "Roger Felipe Pereira",
      "quantidadeRepresentantes": 1,
      "criadoEm": "2026-08-16T02:49:31.707Z"
    }
  ],
  "pagina": 0, "tamanho": 10, "totalElementos": 1, "totalPaginas": 1,
  "primeira": true, "ultima": true
}
```

### Resumo

```http
GET /api/v1/empresas/resumo
```

```json
{
  "total": 2,
  "ativas": 1,
  "inativas": 1,
  "ativasNaReceita": 2,
  "cadastradasUltimos30Dias": 2,
  "totalRepresentantes": 2,
  "capitalSocialTotal": 70000.0,
  "percentualAtivas": 50.0,
  "topUfs": [{ "chave": "SC", "rotulo": "SC", "quantidade": 2 }],
  "topCnaes": [
    { "chave": "6202300", "rotulo": "Desenvolvimento e licenciamento de programas...", "quantidade": 1 }
  ]
}
```

Tudo é calculado por agregação no MongoDB — a coleção inteira nunca é trazida para a memória.

### Cadastrar

```http
POST /api/v1/empresas
Content-Type: application/json
```

```json
{
  "cnpj": "53.291.228/0001-44",
  "razaoSocial": "SOLICITI - SOLUCOES INTELIGENTE EM LICITACOES LTDA",
  "nomeFantasia": "SOLICITI",
  "situacaoCadastral": "ATIVA",
  "naturezaJuridica": "Sociedade Empresária Limitada",
  "porte": "ME",
  "capitalSocial": 20000.00,
  "dataInicioAtividade": "2023-12-22",
  "email": "contato@soliciti.com.br",
  "endereco": {
    "tipoLogradouro": "AVENIDA",
    "logradouro": "Minas Gerais",
    "numero": "649",
    "complemento": "Sala 2",
    "bairro": "Estados",
    "cep": "89086-823",
    "municipio": "Indaial",
    "uf": "SC",
    "codigoMunicipio": "8147"
  },
  "cnaePrincipal": "6202300",
  "cnaesSecundarios": ["6203100", "6204000"],
  "representantes": [
    {
      "nomeCompleto": "Roger Felipe Pereira",
      "cpf": "123.456.789-09",
      "telefone": "(47) 99999-8888",
      "email": "roger@soliciti.com.br",
      "cargo": "Sócio-Administrador",
      "principal": true
    }
  ],
  "observacoes": null
}
```

`201 Created` com `Location: /api/v1/empresas/{id}` e a empresa completa no corpo.

**Notas:**

- CNPJ, CPF, telefone e CEP aceitam máscara — são normalizados no domínio.
- `cnaePrincipal` e `cnaesSecundarios` levam **apenas códigos**; a descrição é resolvida no
  catálogo local. Código inexistente → `422 CNAE_NAO_ENCONTRADO`.
- Se nenhum representante for marcado como `principal`, o primeiro assume.
- Um código repetido entre principal e secundários é ignorado silenciosamente.

### Atualizar

```http
PUT /api/v1/empresas/{id}
```

Mesmo corpo, **sem `cnpj`** — ele identifica a empresa e não pode mudar. `endereco`,
`cnaePrincipal` e `representantes` omitidos preservam os valores atuais.

### Status e remoção

```http
PATCH  /api/v1/empresas/{id}/ativar       → 200, empresa com status ATIVA
PATCH  /api/v1/empresas/{id}/desativar    → 200, empresa com status INATIVA
DELETE /api/v1/empresas/{id}              → 204, sem corpo
```

Ativar e desativar são idempotentes.

---

## CNAEs

```http
GET  /api/v1/cnaes?termo=desenvolvimento&limite=20
GET  /api/v1/cnaes/{codigo}
GET  /api/v1/cnaes/total
POST /api/v1/cnaes/sincronizar?origem=arquivo    # ou origem=api
```

A busca aceita código (`6202`) ou trecho da descrição, e **ignora acentos** — `acucar` encontra
"Fabricação de açúcar". Isso funciona porque cada documento guarda uma cópia normalizada da
descrição no campo `busca`.

```json
[
  {
    "codigo": "6202300",
    "codigoFormatado": "6202-3/00",
    "descricao": "Desenvolvimento e licenciamento de programas de computador customizáveis",
    "rotulo": "6202-3/00 - Desenvolvimento e licenciamento de programas de computador customizáveis"
  }
]
```

`origem=arquivo` (padrão) usa o snapshot versionado — offline e sem custo.
`origem=api` chama a Lista CNAE e consome créditos.

---

## Consulta de CNPJ

```http
GET /api/v1/consulta-cnpj/{cnpj}
```

Consulta a Receita e devolve um **rascunho** já no formato do `POST /empresas`:

```json
{
  "jaCadastrada": false,
  "pendencias": [
    "Informe o CPF completo de PABLO DE SOUSA BARROS ESCURRA (a Receita devolve mascarado: ***763352**)."
  ],
  "sugestao": {
    "cnpj": "53291228000144",
    "razaoSocial": "SOLICITI - SOLUCOES INTELIGENTE EM LICITACOES LTDA",
    "nomeFantasia": "SOLICITI",
    "situacaoCadastral": "ATIVA",
    "porte": "ME",
    "capitalSocial": 20000.0,
    "endereco": { "logradouro": "MINAS GERAIS  ATE 698/699", "cep": "89086823", "uf": "SC", "...": "..." },
    "cnaePrincipal": "6202300",
    "cnaesSecundarios": ["6203100", "8599604", "7020400", "6204000", "8211300"],
    "representantes": [
      { "nomeCompleto": "PABLO DE SOUSA BARROS ESCURRA", "telefone": "6832264050", "principal": true }
    ]
  },
  "quadroSocietario": [
    { "nome": "PABLO DE SOUSA BARROS ESCURRA", "cpfMascarado": "***763352**", "qualificacao": "Sócio-Administrador" }
  ],
  "telefones": ["(68) 3226-4050"]
}
```

O frontend espalha `sugestao` no formulário e mostra `pendencias` em destaque.

---

## Erros

```json
{
  "codigo": "PAYLOAD_INVALIDO",
  "mensagem": "Verifique os campos informados",
  "status": 400,
  "caminho": "/api/v1/empresas",
  "momento": "2026-08-16T02:50:00.633818Z",
  "campos": [
    { "campo": "representantes[0].cpf", "mensagem": "CPF do representante e obrigatorio" }
  ]
}
```

| Código | HTTP | Quando |
|---|---|---|
| `VALIDACAO` | 400 | Regra de domínio violada (CNPJ inválido, sem representante...) |
| `PAYLOAD_INVALIDO` | 400 | Bean Validation falhou; vem com `campos` |
| `CORPO_INVALIDO` | 400 | JSON malformado |
| `EMPRESA_NAO_ENCONTRADA` | 404 | Id ou CNPJ não existe na plataforma |
| `CNPJ_NAO_ENCONTRADO` | 404 | CNPJ não existe na base da Receita |
| `EMPRESA_JA_CADASTRADA` | 409 | CNPJ duplicado |
| `CNAE_NAO_ENCONTRADO` | 422 | Código fora do catálogo local |
| `CONSULTA_EXTERNA_FALHOU` | 502 | Open CNPJ ou Lista CNAE indisponível / rate limit |
| `ERRO_INTERNO` | 500 | Falha inesperada |

---

## CORS

Liberado apenas para as origens em `mariposa.cors.origens` (variável `CORS_ORIGINS`), por padrão
`http://localhost:5173`. Em desenvolvimento o Vite faz proxy, então o CORS nem entra em jogo.
