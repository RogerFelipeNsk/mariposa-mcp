package br.com.mariposa.domain.exception;

public class CnaeNaoEncontradoException extends DomainException {

    public CnaeNaoEncontradoException(String codigo) {
        super("CNAE nao encontrado no catalogo local: " + codigo);
    }

    @Override
    public String codigo() {
        return "CNAE_NAO_ENCONTRADO";
    }
}
