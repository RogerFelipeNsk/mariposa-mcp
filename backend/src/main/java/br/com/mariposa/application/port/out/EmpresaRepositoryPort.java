package br.com.mariposa.application.port.out;

import br.com.mariposa.application.query.FiltroEmpresas;
import br.com.mariposa.application.query.PaginaEmpresas;
import br.com.mariposa.application.query.ResumoEmpresas;
import br.com.mariposa.domain.model.empresa.Empresa;
import br.com.mariposa.domain.model.empresa.EmpresaId;
import br.com.mariposa.domain.model.vo.Cnpj;
import java.util.Optional;

/**
 * Porta de saida de persistencia (driven port).
 *
 * <p>Note que a assinatura fala apenas a lingua do dominio -- {@link Empresa},
 * {@link Cnpj}, {@link EmpresaId}. Trocar MongoDB por Postgres significa escrever
 * um novo adapter, sem tocar em uma linha de regra de negocio.
 */
public interface EmpresaRepositoryPort {

    /** Insere ou atualiza; devolve o agregado persistido. */
    Empresa salvar(Empresa empresa);

    Optional<Empresa> porId(EmpresaId id);

    Optional<Empresa> porCnpj(Cnpj cnpj);

    boolean existePorCnpj(Cnpj cnpj);

    /** Remove definitivamente. Para desativacao logica use {@code Empresa#desativar()}. */
    void remover(EmpresaId id);

    PaginaEmpresas listar(FiltroEmpresas filtro);

    /** Metricas agregadas, calculadas no banco para nao trazer a colecao inteira. */
    ResumoEmpresas resumo();
}
