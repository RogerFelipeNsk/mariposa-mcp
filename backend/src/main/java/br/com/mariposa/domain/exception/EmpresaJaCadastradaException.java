package br.com.mariposa.domain.exception;

import br.com.mariposa.domain.model.vo.Cnpj;

public class EmpresaJaCadastradaException extends DomainException {

    public EmpresaJaCadastradaException(Cnpj cnpj) {
        super("Ja existe uma empresa cadastrada com o CNPJ " + cnpj.formatado());
    }

    @Override
    public String codigo() {
        return "EMPRESA_JA_CADASTRADA";
    }
}
