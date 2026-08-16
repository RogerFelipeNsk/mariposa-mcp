package br.com.mariposa.adapter.in.mcp;

import br.com.mariposa.application.port.in.RegistrarMetricasUseCase;
import java.util.Arrays;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;

/**
 * Envolve todas as ferramentas de um {@link ToolCallbackProvider} com medicao.
 *
 * <p>O Spring AI so enxerga um provider de ferramentas -- ele nao sabe que cada
 * uma esta decorada. E o ponto de um decorador: acrescentar comportamento sem
 * mexer nem nas ferramentas nem em quem as consome.
 */
public final class McpMetricas {

    private McpMetricas() {
    }

    public static ToolCallbackProvider instrumentar(
            ToolCallbackProvider original, RegistrarMetricasUseCase registrar, String instancia) {

        ToolCallback[] instrumentadas = Arrays.stream(original.getToolCallbacks())
                .map(callback -> (ToolCallback) new ToolCallbackComMetricas(callback, registrar, instancia))
                .toArray(ToolCallback[]::new);

        return () -> instrumentadas;
    }
}
