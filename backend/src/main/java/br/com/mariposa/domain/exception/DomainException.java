package br.com.mariposa.domain.exception;

/**
 * Raiz de todas as excecoes de negocio. O nucleo nao conhece HTTP, MCP ou banco:
 * ele apenas sinaliza que uma regra foi violada. Cabe a cada adapter de entrada
 * traduzir isso para o seu protocolo (status HTTP, erro JSON-RPC, etc).
 */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String mensagem) {
        super(mensagem);
    }

    protected DomainException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }

    /** Codigo estavel e legivel por maquina, usado nas respostas de erro. */
    public abstract String codigo();
}
