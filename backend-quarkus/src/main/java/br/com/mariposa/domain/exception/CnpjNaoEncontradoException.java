package br.com.mariposa.domain.exception;

import br.com.mariposa.domain.model.vo.Cnpj;

public class CnpjNaoEncontradoException extends DomainException {

    public CnpjNaoEncontradoException(Cnpj cnpj) {
        super("CNPJ nao encontrado na base da Receita Federal: " + cnpj.formatado());
    }

    @Override
    public String codigo() {
        return "CNPJ_NAO_ENCONTRADO";
    }
}
