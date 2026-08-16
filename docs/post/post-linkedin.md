# Post para o LinkedIn

**Versão principal: 2.917 caracteres** — cabe no limite de 3.000 do LinkedIn, com folga para
ajustes. A variação curta tem 1.030.

Versão principal pronta para copiar. Depois: variação curta, blocos opcionais e a lista de dados
usados (todos verificados no projeto).

---

## Versão principal

> Ninguém gosta de preencher formulário grande.
>
> Vinte campos na mão, um por um. É a parte mais chata de qualquer cadastro — e a que mais gera
> erro de digitação.
>
> Peguei um projeto que eu já tinha em Go e refiz em Java com Spring, atacando essa dor. É um
> backend que cadastra empresas por dois caminhos: uma API REST e um servidor MCP, que conecta
> direto na IA que você já usa. Aí você conversa com ela e ela cadastra.
>
> A versão anterior já tinha sido ótima. Subi um PDF com o cartão CNPJ, pedi para cadastrar, e ela
> fez. Faltou um dado, me perguntou, eu respondi, e o cadastro saiu perfeito.
>
> Mas ainda dava trabalho: baixar o PDF, anexar no chat, esperar extrair.
>
> Agora conectei na API da Open CNPJ. Só o CNPJ já traz razão social, nome fantasia, endereço
> completo, porte, capital social, situação na Receita e todos os CNAEs.
>
> **O cadastro inteiro sai de um número.**
>
> Sobrou um campo. Por regra de negócio toda empresa precisa de um representante legal com CPF — e
> o CPF vem mascarado no quadro societário da Receita (`***763352**`). Foi o único dado digitado.
>
> E acho isso o certo. O sistema não inventa CPF: ele diz o que falta e pergunta.
>
> ---
>
> **O que o Spring resolveu, na prática:**
>
> → **Configuração em .yml faz um trabalho absurdo.** Trocar o transporte do MCP para o padrão
> atual (Streamable HTTP): uma linha. Ligar virtual threads do Java 21: uma linha. Sete
> dependências declaradas viram 96 bibliotecas resolvidas e configuradas sozinhas.
>
> → **O schema das ferramentas MCP é gerado da assinatura do método.** O JSON Schema que a IA
> enxerga sai do próprio parâmetro. Não tem como divergir do código: são a mesma coisa.
>
> → **Um núcleo, dois protocolos.** O controller REST e a ferramenta MCP consomem exatamente os
> mesmos casos de uso. Nenhuma regra é escrita duas vezes.
>
> → **Health check de verdade, Swagger e reinício em 2s** sem escrever uma linha para isso.
>
> Montei arquitetura hexagonal com ports & adapters e injeção de dependência explícita. O detalhe
> que mais gostei: **o núcleo de negócio não tem uma linha de Spring.** Os casos de uso são Java
> puro, e os testes de regra rodam com `new` e fakes — 8 testes em 0,1s, sem banco e sem subir
> contexto. Tem até teste que quebra o build se alguém importar Spring no domínio.
>
> Framework é ótimo nas bordas. No miolo, atrapalha.
>
> ---
>
> **Depois instrumentei tudo com métricas** — cada inicialização e cada chamada gravando no banco.
> Duas coisas apareceram:
>
> A primeira, satisfatória: REST e MCP têm latência praticamente idêntica, 307ms contra 291ms.
> Faz sentido, é o mesmo núcleo dos dois lados — mas ver confirmado no dado foi bom.
>
> A segunda, menos: apareceram 4 falhas seguidas numa ferramenta em poucos minutos. Fui investigar
> e achei um bug meu — uma atualização parcial apagando campos em silêncio e ainda respondendo
> "sucesso".
>
> Eu não tinha percebido. O gráfico percebeu.
>
> Métrica não é enfeite de dashboard. É o que te conta o que você não viu.

---

## Variação curta

> Ninguém gosta de preencher formulário grande.
>
> Refiz em Java com Spring um projeto que eu tinha em Go: um backend que cadastra empresas por API
> REST e por MCP — esse segundo conecta direto na sua IA, e você cadastra conversando.
>
> Antes eu subia o PDF do cartão CNPJ e pedia para ela cadastrar. Funcionava, mas dava trabalho.
> Agora conectei na API da Open CNPJ: **só o CNPJ preenche o cadastro inteiro.**
>
> Sobrou um campo — o CPF do representante, que a Receita devolve mascarado. O sistema não inventa:
> avisa o que falta e pergunta.
>
> Do Spring, o que mais me impressionou: trocar o transporte do MCP foi uma linha de .yml, e o
> schema que a IA enxerga é gerado da assinatura do método — não tem como divergir do código.
>
> Montei arquitetura hexagonal com o núcleo sem uma linha de framework. Testes de regra rodam em
> 0,1s, sem banco e sem subir contexto.
>
> E instrumentei com métricas. Na primeira semana elas me entregaram um bug meu: uma atualização
> parcial apagando campos em silêncio. Eu não tinha percebido — o gráfico percebeu.

---

## Blocos opcionais

**Métricas com mais números (se o público for técnico):**

> Nos primeiros dados: 98 chamadas, 93,9% de sucesso, p50 de 131ms e p95 de 1.001ms. Essa distância
> entre p50 e p95 é o dado mais útil — a média (304ms) não descreve nem as rápidas nem as lentas.

**Cold start, se quiser falar de custo de infra:**

> Um número que me surpreendeu: o mesmo boot leva 7,4s na minha máquina e 22,9s no Fly, porque lá é
> 1 vCPU contra 10. Com a máquina hibernando, a primeira requisição levou 30 segundos. É o preço de
> rodar barato — e eu só soube porque estava medindo.

**Custo de dependência externa:**

> Detalhe que evita dor de cabeça: os 1.359 CNAEs eu busquei uma vez, versionei no repositório e
> replico no banco no primeiro boot. O cadastro nunca depende de API externa nem gasta crédito para
> preencher um autocomplete.

**Gancho de conversa no fim:**

> Falta resolver autenticação e testar com usuário de verdade. Se você já fez algo com MCP, me
> conta como foi.

**Se quiser citar as outras linguagens:** o `mcp-shoes` tem também versões em C# e Java sem Spring,
além da Go. Dá para trocar "que eu já tinha feito em Go" por "que eu já tinha feito em Go, C# e
Java puro" — mas aí talvez renda um post separado só sobre isso.

---

## Dados usados (verificados no projeto)

| Afirmação | Fonte |
|---|---|
| Só o CNPJ preenche o cadastro | `GET /api/v1/consulta-cnpj/{cnpj}` testado em produção |
| CPF mascarado (`***763352**`) | resposta real do QSA da Open CNPJ |
| 7 dependências → 96 jars | `mvn dependency:list -DincludeScope=runtime` |
| Transporte MCP em uma linha | `spring.ai.mcp.server.protocol: STREAMABLE` |
| Virtual threads em uma linha | `spring.threads.virtual.enabled: true` |
| Schema gerado da assinatura | `@Tool` / `@ToolParam` → `tools/list` |
| Núcleo sem Spring | 0 de 56 arquivos em `domain/` + `application/` importam `org.springframework` |
| 8 testes em 0,1s | `mvn test -Dtest=EmpresaServiceTest` → 0,110s |
| Teste que quebra o build | 8 regras ArchUnit em `ArquiteturaHexagonalTest` |
| REST 307ms vs MCP 291ms | `metricas_chamadas`, 98 chamadas, 16/08/2026 |
| 98 chamadas · 93,9% · p50 131ms · p95 1.001ms | mesma janela |
| Boot 7,4s local vs 22,9s no Fly · 30,5s cold start | `metricas_inicializacoes` |
| 1.359 CNAEs versionados | `backend/src/main/resources/data/cnaes.json` |
| Bug achado pelas métricas | `docs/analise-metricas-2026-08-16.md`, seção 3 |

**Deixei fora do post:** a API ainda não tem autenticação.

---

## Hashtags

`#java` `#springboot` `#mcp` `#ia` `#backend` `#arquiteturadesoftware` `#devbr`

Três a cinco costuma render mais que uma lista longa.
