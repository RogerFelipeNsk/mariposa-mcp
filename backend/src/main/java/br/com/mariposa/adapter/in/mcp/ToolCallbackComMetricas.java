package br.com.mariposa.adapter.in.mcp;

import br.com.mariposa.application.port.in.RegistrarMetricasUseCase;
import br.com.mariposa.domain.exception.DomainException;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

/**
 * Decorador que cronometra uma ferramenta MCP.
 *
 * <p>Poderiamos ter medido o MCP pelo interceptor HTTP, mas toda chamada MCP e um
 * {@code POST /mcp} -- o resumo mostraria uma unica operacao gigante em vez de
 * dizer <i>qual</i> ferramenta a IA usou. Envolvendo cada {@link ToolCallback},
 * registramos o nome real: {@code cadastrar_empresa}, {@code consultar_cnpj}...
 *
 * <p>O decorador nao muda comportamento nenhum: repassa a chamada, mede o tempo e
 * deixa a excecao subir. Se o registro da metrica falhar, a ferramenta segue
 * funcionando.
 */
class ToolCallbackComMetricas implements ToolCallback {

    private final ToolCallback delegado;
    private final RegistrarMetricasUseCase registrar;
    private final String instancia;

    ToolCallbackComMetricas(ToolCallback delegado, RegistrarMetricasUseCase registrar, String instancia) {
        this.delegado = delegado;
        this.registrar = registrar;
        this.instancia = instancia;
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return delegado.getToolDefinition();
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return delegado.getToolMetadata();
    }

    @Override
    public String call(String entrada) {
        return medir(() -> delegado.call(entrada));
    }

    @Override
    public String call(String entrada, ToolContext contexto) {
        return medir(() -> delegado.call(entrada, contexto));
    }

    private String medir(java.util.function.Supplier<String> execucao) {
        long inicio = System.nanoTime();
        String codigoErro = null;
        boolean sucesso = false;
        try {
            String resultado = execucao.get();
            sucesso = true;
            return resultado;
        } catch (RuntimeException e) {
            codigoErro = codigoDe(e);
            throw e;
        } finally {
            long duracaoMs = (System.nanoTime() - inicio) / 1_000_000;
            registrar.registrarChamada(EventoChamada.mcp(
                    getToolDefinition().name(), duracaoMs, sucesso, codigoErro, instancia));
        }
    }

    /**
     * Encontra a excecao de dominio na cadeia de causas.
     *
     * <p>O Spring AI invoca o metodo da ferramenta por reflexao e envolve o que
     * for lancado. Um {@code catch (DomainException)} direto nunca casaria, e toda
     * falha de negocio apareceria nas metricas como ERRO_INTERNO -- foi
     * exatamente o que aconteceu no primeiro teste.
     */
    private static String codigoDe(Throwable erro) {
        for (Throwable atual = erro; atual != null; atual = atual.getCause()) {
            if (atual instanceof DomainException dominio) {
                return dominio.codigo();
            }
            if (atual.getCause() == atual) {
                break; // ciclo defensivo
            }
        }
        return "ERRO_INTERNO";
    }
}
