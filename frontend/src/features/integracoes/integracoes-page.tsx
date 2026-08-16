import { Bot, Database, ExternalLink, Globe } from 'lucide-react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { PageHeader } from '@/components/layout/page-header'
import { BACKEND_URL, MCP_URL, SWAGGER_URL } from '@/lib/config'

/**
 * Pagina de referencia das integracoes. Serve como documentacao viva: mostra ao
 * usuario que a mesma capacidade do formulario esta disponivel por MCP.
 */
export function IntegracoesPage() {
  return (
    <div className="mx-auto max-w-4xl space-y-6 p-6">
      <PageHeader
        titulo="Integracoes"
        descricao="Como este backend conversa com o mundo -- por HTTP e por MCP."
        acao={
          <a
            href={SWAGGER_URL}
            target="_blank"
            rel="noreferrer"
            className="inline-flex items-center gap-1.5 text-sm font-medium text-primary hover:underline"
          >
            Swagger UI <ExternalLink className="size-3.5" />
          </a>
        }
      />

      <p className="text-sm text-muted-foreground">
        Backend conectado: <code className="font-mono text-xs">{BACKEND_URL}</code>
      </p>

      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <Bot className="size-4 text-primary" /> Servidor MCP (Streamable HTTP)
          </CardTitle>
          <CardDescription>
            Conecte um cliente de IA e peca para cadastrar empresas conversando.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-3 text-sm">
          <p className="text-muted-foreground">Endpoint:</p>
          <pre className="overflow-x-auto rounded-md bg-muted p-3 font-mono text-xs">{MCP_URL}</pre>
          <p className="text-muted-foreground">Para conectar um cliente de IA:</p>
          <pre className="overflow-x-auto rounded-md bg-muted p-3 font-mono text-xs">
            claude mcp add --transport http mariposa {MCP_URL}
          </pre>
          <p className="text-muted-foreground">
            Ferramentas publicadas: <code className="font-mono text-xs">listar_empresas</code>,{' '}
            <code className="font-mono text-xs">buscar_empresa</code>,{' '}
            <code className="font-mono text-xs">resumo_empresas</code>,{' '}
            <code className="font-mono text-xs">cadastrar_empresa</code>,{' '}
            <code className="font-mono text-xs">atualizar_empresa</code>,{' '}
            <code className="font-mono text-xs">ativar_empresa</code>,{' '}
            <code className="font-mono text-xs">desativar_empresa</code>,{' '}
            <code className="font-mono text-xs">remover_empresa</code>,{' '}
            <code className="font-mono text-xs">consultar_cnpj</code>,{' '}
            <code className="font-mono text-xs">buscar_cnaes</code>,{' '}
            <code className="font-mono text-xs">sincronizar_cnaes</code>.
          </p>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <Globe className="size-4 text-primary" /> Open CNPJ
          </CardTitle>
          <CardDescription>Consulta publica dos dados cadastrais na Receita Federal.</CardDescription>
        </CardHeader>
        <CardContent className="text-sm text-muted-foreground">
          Usada pelo botao <strong>Buscar</strong> do formulario. O backend higieniza a resposta
          (datas "0000-00-00", telefones invalidos, capital com virgula) antes de devolver.
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <Database className="size-4 text-primary" /> Catalogo de CNAEs
          </CardTitle>
          <CardDescription>Replicado da Lista CNAE para o nosso MongoDB.</CardDescription>
        </CardHeader>
        <CardContent className="text-sm text-muted-foreground">
          A API externa e chamada apenas na sincronizacao. O autocomplete do formulario e o
          cadastro leem sempre o catalogo local, sem consumir creditos.
        </CardContent>
      </Card>
    </div>
  )
}
