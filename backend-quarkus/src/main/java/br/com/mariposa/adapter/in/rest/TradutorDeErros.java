package br.com.mariposa.adapter.in.rest;

import br.com.mariposa.adapter.in.rest.dto.ErroResponse;
import br.com.mariposa.domain.exception.CnaeNaoEncontradoException;
import br.com.mariposa.domain.exception.CnpjNaoEncontradoException;
import br.com.mariposa.domain.exception.ConsultaExternaException;
import br.com.mariposa.domain.exception.DomainException;
import br.com.mariposa.domain.exception.EmpresaJaCadastradaException;
import br.com.mariposa.domain.exception.EmpresaNaoEncontradaException;
import br.com.mariposa.domain.exception.ValidacaoException;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.List;
import java.util.Map;
import org.jboss.logging.Logger;

/**
 * Traduz excecoes de dominio para status HTTP.
 *
 * <p>Equivalente ao {@code GlobalExceptionHandler} do Spring, com uma diferenca de
 * modelo: em Jakarta REST cada mapeamento e um {@code ExceptionMapper} tipado, e
 * nao um metodo anotado num unico advice. O efeito e o mesmo -- inclusive a
 * decisao de que traduzir excecao em status e responsabilidade do adapter.
 */
public final class TradutorDeErros {

    private static final Logger log = Logger.getLogger(TradutorDeErros.class);

    /** Chave lida pelo filtro de metricas para saber qual erro ocorreu. */
    public static final String PROPRIEDADE_CODIGO_ERRO = "mariposa.codigoErro";

    /**
     * Status por tipo de excecao, como inteiro.
     *
     * <p>Nao da para usar {@code Response.Status} aqui: o enum do Jakarta REST nao
     * tem 422 (Unprocessable Entity), entao {@code fromStatusCode(422)} devolve
     * null e {@code Map.of} recusa. Codigo inteiro resolve e ainda deixa o
     * mapeamento explicito.
     */
    private static final Map<Class<? extends DomainException>, Integer> STATUS = Map.of(
            EmpresaNaoEncontradaException.class, 404,
            CnpjNaoEncontradoException.class, 404,
            EmpresaJaCadastradaException.class, 409,
            CnaeNaoEncontradoException.class, 422,
            ValidacaoException.class, 400,
            ConsultaExternaException.class, 502);

    private TradutorDeErros() {
    }

    /** Um unico mapper cobre toda a hierarquia de {@link DomainException}. */
    @Provider
    public static class DominioMapper implements ExceptionMapper<DomainException> {

        @Context
        UriInfo uriInfo;

        @Context
        ContainerRequestContext requisicao;

        @Override
        public Response toResponse(DomainException e) {
            int status = STATUS.getOrDefault(e.getClass(), 400);
            if (status == 502) {
                log.warnf("Falha em servico externo: %s", e.getMessage());
            }
            marcar(requisicao, e.codigo());
            return Response.status(status)
                    .entity(ErroResponse.de(e.codigo(), e.getMessage(), status, caminho()))
                    .build();
        }

        private String caminho() {
            return uriInfo == null ? null : normalizar(uriInfo.getPath());
        }
    }

    /** Bean Validation falhou no payload: devolve os erros por campo. */
    @Provider
    public static class ValidacaoMapper implements ExceptionMapper<ConstraintViolationException> {

        @Context
        UriInfo uriInfo;

        @Context
        ContainerRequestContext requisicao;

        @Override
        public Response toResponse(ConstraintViolationException e) {
            List<ErroResponse.ErroDeCampo> campos = e.getConstraintViolations().stream()
                    .map(v -> new ErroResponse.ErroDeCampo(nomeDoCampo(v.getPropertyPath().toString()), v.getMessage()))
                    .toList();

            marcar(requisicao, "PAYLOAD_INVALIDO");
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(ErroResponse.comCampos("PAYLOAD_INVALIDO", "Verifique os campos informados",
                            400, uriInfo == null ? null : normalizar(uriInfo.getPath()), campos))
                    .build();
        }

        /** O caminho vem como "cadastrar.request.cnpj"; interessa so o final. */
        private static String nomeDoCampo(String caminho) {
            int corte = caminho.indexOf('.', caminho.indexOf('.') + 1);
            return corte > 0 ? caminho.substring(corte + 1) : caminho;
        }
    }

    /** Rede de seguranca: qualquer coisa nao prevista vira 500 sem vazar stack trace. */
    @Provider
    public static class InesperadoMapper implements ExceptionMapper<RuntimeException> {

        @Context
        UriInfo uriInfo;

        @Context
        ContainerRequestContext requisicao;

        @Override
        public Response toResponse(RuntimeException e) {
            if (e instanceof jakarta.ws.rs.WebApplicationException web) {
                return web.getResponse(); // 404 de rota, 405, etc: deixa passar
            }
            log.error("Erro inesperado ao processar a requisicao", e);
            marcar(requisicao, "ERRO_INTERNO");
            return Response.serverError()
                    .entity(ErroResponse.de("ERRO_INTERNO", "Erro interno ao processar a requisicao",
                            500, uriInfo == null ? null : normalizar(uriInfo.getPath())))
                    .build();
        }
    }

    /** getPath() ja pode vir com barra inicial: evita gerar "//api/...". */
    private static String normalizar(String caminho) {
        return caminho.startsWith("/") ? caminho : "/" + caminho;
    }

    private static void marcar(ContainerRequestContext requisicao, String codigo) {
        if (requisicao != null) {
            requisicao.setProperty(PROPRIEDADE_CODIGO_ERRO, codigo);
        }
    }
}
