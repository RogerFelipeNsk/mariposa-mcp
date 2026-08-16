package br.com.mariposa.adapter.in.mcp;

import br.com.mariposa.application.port.in.RegistrarMetricasUseCase;
import br.com.mariposa.config.IdentidadeInstancia;
import br.com.mariposa.domain.exception.DomainException;
import br.com.mariposa.domain.model.metrica.EventoChamada;
import io.quarkiverse.mcp.server.Tool;
import jakarta.annotation.Priority;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;

/**
 * Cronometra cada ferramenta MCP.
 *
 * <p>Na versao Spring isso era um <b>decorador</b> envolvendo cada
 * {@code ToolCallback}. Aqui e um <b>interceptor CDI</b>: o container envolve as
 * classes anotadas com {@link Medido} e passa por este metodo antes e depois de
 * cada chamada. Menos codigo, e o nome da ferramenta sai direto da anotacao
 * {@code @Tool} do metodo invocado.
 *
 * <p>Sem isso, toda chamada MCP apareceria nas metricas como um unico POST /mcp.
 */
@Medido
@Interceptor
@Priority(Interceptor.Priority.APPLICATION)
public class MetricaMcpInterceptor {

    private final RegistrarMetricasUseCase registrar;
    private final IdentidadeInstancia identidade;

    public MetricaMcpInterceptor(RegistrarMetricasUseCase registrar, IdentidadeInstancia identidade) {
        this.registrar = registrar;
        this.identidade = identidade;
    }

    @AroundInvoke
    Object medir(InvocationContext contexto) throws Exception {
        Tool tool = contexto.getMethod().getAnnotation(Tool.class);
        if (tool == null) {
            return contexto.proceed(); // metodo que nao e ferramenta: passa direto
        }

        long inicio = System.nanoTime();
        String codigoErro = null;
        boolean sucesso = false;
        try {
            Object resultado = contexto.proceed();
            sucesso = true;
            return resultado;
        } catch (Exception e) {
            codigoErro = codigoDe(e);
            throw e;
        } finally {
            long duracaoMs = (System.nanoTime() - inicio) / 1_000_000;
            registrar.registrarChamada(EventoChamada.mcp(
                    tool.name(), duracaoMs, sucesso, codigoErro, identidade.id()));
        }
    }

    /** Percorre a cadeia de causas ate achar a excecao de dominio. */
    private static String codigoDe(Throwable erro) {
        for (Throwable atual = erro; atual != null; atual = atual.getCause()) {
            if (atual instanceof DomainException dominio) {
                return dominio.codigo();
            }
            if (atual.getCause() == atual) {
                break;
            }
        }
        return "ERRO_INTERNO";
    }
}
