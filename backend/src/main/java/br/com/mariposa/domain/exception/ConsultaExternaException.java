package br.com.mariposa.domain.exception;

/** Falha ao conversar com um servico externo (Open CNPJ, Lista CNAE...). */
public class ConsultaExternaException extends DomainException {

    public ConsultaExternaException(String mensagem) {
        super(mensagem);
    }

    public ConsultaExternaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    @Override
    public String codigo() {
        return "CONSULTA_EXTERNA_FALHOU";
    }
}
