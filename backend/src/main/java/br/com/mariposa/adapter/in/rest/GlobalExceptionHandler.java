package br.com.mariposa.adapter.in.rest;

import br.com.mariposa.adapter.in.rest.dto.ErroResponse;
import br.com.mariposa.domain.exception.CnaeNaoEncontradoException;
import br.com.mariposa.domain.exception.CnpjNaoEncontradoException;
import br.com.mariposa.domain.exception.ConsultaExternaException;
import br.com.mariposa.domain.exception.DomainException;
import br.com.mariposa.domain.exception.EmpresaJaCadastradaException;
import br.com.mariposa.domain.exception.EmpresaNaoEncontradaException;
import br.com.mariposa.domain.exception.ValidacaoException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduz excecoes de dominio para status HTTP.
 *
 * <p>Esse mapeamento e uma decisao <b>do adapter</b>, nao do dominio: o mesmo
 * {@link EmpresaNaoEncontradaException} vira 404 aqui e uma mensagem de erro
 * JSON-RPC no adapter MCP.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(EmpresaNaoEncontradaException.class)
    public ResponseEntity<ErroResponse> naoEncontrada(
            EmpresaNaoEncontradaException e, HttpServletRequest req) {
        return responder(e, HttpStatus.NOT_FOUND, req);
    }

    @ExceptionHandler(CnpjNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> cnpjNaoEncontrado(
            CnpjNaoEncontradoException e, HttpServletRequest req) {
        return responder(e, HttpStatus.NOT_FOUND, req);
    }

    @ExceptionHandler(CnaeNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> cnaeNaoEncontrado(
            CnaeNaoEncontradoException e, HttpServletRequest req) {
        return responder(e, HttpStatus.UNPROCESSABLE_ENTITY, req);
    }

    @ExceptionHandler(EmpresaJaCadastradaException.class)
    public ResponseEntity<ErroResponse> jaCadastrada(
            EmpresaJaCadastradaException e, HttpServletRequest req) {
        return responder(e, HttpStatus.CONFLICT, req);
    }

    @ExceptionHandler(ValidacaoException.class)
    public ResponseEntity<ErroResponse> validacao(ValidacaoException e, HttpServletRequest req) {
        return responder(e, HttpStatus.BAD_REQUEST, req);
    }

    @ExceptionHandler(ConsultaExternaException.class)
    public ResponseEntity<ErroResponse> consultaExterna(ConsultaExternaException e, HttpServletRequest req) {
        log.warn("Falha em servico externo: {}", e.getMessage());
        return responder(e, HttpStatus.BAD_GATEWAY, req);
    }

    /** Rede de seguranca para qualquer excecao de dominio nova que ainda nao tenha mapeamento. */
    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ErroResponse> dominio(DomainException e, HttpServletRequest req) {
        return responder(e, HttpStatus.BAD_REQUEST, req);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> payloadInvalido(
            MethodArgumentNotValidException e, HttpServletRequest req) {

        List<ErroResponse.ErroDeCampo> campos = e.getBindingResult().getFieldErrors().stream()
                .map(f -> new ErroResponse.ErroDeCampo(f.getField(), f.getDefaultMessage()))
                .toList();

        marcarCodigo(req, "PAYLOAD_INVALIDO");
        return ResponseEntity.badRequest().body(ErroResponse.comCampos(
                "PAYLOAD_INVALIDO",
                "Verifique os campos informados",
                HttpStatus.BAD_REQUEST.value(),
                req.getRequestURI(),
                campos));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponse> corpoIlegivel(
            HttpMessageNotReadableException e, HttpServletRequest req) {
        marcarCodigo(req, "CORPO_INVALIDO");
        return ResponseEntity.badRequest().body(ErroResponse.de(
                "CORPO_INVALIDO",
                "Nao foi possivel interpretar o corpo da requisicao (JSON malformado?)",
                HttpStatus.BAD_REQUEST.value(),
                req.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> inesperado(Exception e, HttpServletRequest req) {
        log.error("Erro inesperado em {} {}", req.getMethod(), req.getRequestURI(), e);
        marcarCodigo(req, "ERRO_INTERNO");
        return ResponseEntity.internalServerError().body(ErroResponse.de(
                "ERRO_INTERNO",
                "Erro interno ao processar a requisicao",
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                req.getRequestURI()));
    }

    private static ResponseEntity<ErroResponse> responder(
            DomainException e, HttpStatus status, HttpServletRequest req) {
        marcarCodigo(req, e.codigo());
        return ResponseEntity.status(status).body(
                ErroResponse.de(e.codigo(), e.getMessage(), status.value(), req.getRequestURI()));
    }

    /**
     * Deixa o codigo do erro na requisicao para o {@link MetricaHttpInterceptor} ler.
     *
     * <p>Sem isto, a metrica saberia apenas que houve um 409 -- e nao que ele foi
     * um EMPRESA_JA_CADASTRADA. E o handler ja tem essa informacao na mao.
     */
    private static void marcarCodigo(HttpServletRequest req, String codigo) {
        req.setAttribute(MetricaHttpInterceptor.ATRIBUTO_CODIGO_ERRO, codigo);
    }
}
