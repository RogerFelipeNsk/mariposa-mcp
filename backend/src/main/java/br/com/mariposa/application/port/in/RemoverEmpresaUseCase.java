package br.com.mariposa.application.port.in;

/** Porta de entrada: exclusao definitiva de uma empresa. */
@FunctionalInterface
public interface RemoverEmpresaUseCase {

    void executar(String empresaId);
}
