package br.com.mariposa.domain.exception;

public class EmpresaNaoEncontradaException extends DomainException {

    public EmpresaNaoEncontradaException(String referencia) {
        super("Empresa nao encontrada: " + referencia);
    }

    @Override
    public String codigo() {
        return "EMPRESA_NAO_ENCONTRADA";
    }
}
