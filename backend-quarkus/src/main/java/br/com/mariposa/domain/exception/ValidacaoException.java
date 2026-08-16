package br.com.mariposa.domain.exception;

/** Dado invalido segundo as regras do dominio (CNPJ malformado, campo obrigatorio ausente...). */
public class ValidacaoException extends DomainException {

    public ValidacaoException(String mensagem) {
        super(mensagem);
    }

    @Override
    public String codigo() {
        return "VALIDACAO";
    }
}
