package br.com.mariposa.application;

import br.com.mariposa.application.port.out.CnaeRepositoryPort;
import br.com.mariposa.application.port.out.EmpresaRepositoryPort;
import br.com.mariposa.application.query.FiltroEmpresas;
import br.com.mariposa.application.query.PaginaEmpresas;
import br.com.mariposa.application.query.ResumoEmpresas;
import br.com.mariposa.domain.model.cnae.Cnae;
import br.com.mariposa.domain.model.empresa.AtividadeEconomica;
import br.com.mariposa.domain.model.empresa.Empresa;
import br.com.mariposa.domain.model.empresa.EmpresaId;
import br.com.mariposa.domain.model.empresa.StatusEmpresa;
import br.com.mariposa.domain.model.vo.Cnpj;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Fakes em memoria das portas de saida.
 *
 * <p>Esta classe e a prova pratica do beneficio da arquitetura hexagonal: da para
 * testar todo o servico de aplicacao sem MongoDB, sem Docker e sem contexto do
 * Spring -- basta implementar as interfaces.
 */
final class RepositorioEmMemoria {

    private RepositorioEmMemoria() {
    }

    /** Fake de {@link EmpresaRepositoryPort} sobre um LinkedHashMap. */
    static final class Empresas implements EmpresaRepositoryPort {

        private final Map<String, Empresa> dados = new LinkedHashMap<>();

        @Override
        public Empresa salvar(Empresa empresa) {
            dados.put(empresa.id().valor(), empresa);
            return empresa;
        }

        @Override
        public Optional<Empresa> porId(EmpresaId id) {
            return Optional.ofNullable(dados.get(id.valor()));
        }

        @Override
        public Optional<Empresa> porCnpj(Cnpj cnpj) {
            return dados.values().stream().filter(e -> e.cnpj().equals(cnpj)).findFirst();
        }

        @Override
        public boolean existePorCnpj(Cnpj cnpj) {
            return porCnpj(cnpj).isPresent();
        }

        @Override
        public void remover(EmpresaId id) {
            dados.remove(id.valor());
        }

        @Override
        public PaginaEmpresas listar(FiltroEmpresas filtro) {
            List<Empresa> filtradas = dados.values().stream()
                    .filter(e -> filtro.status() == null || e.status() == filtro.status())
                    .filter(e -> filtro.uf() == null || e.endereco().uf().equals(filtro.uf()))
                    .filter(e -> !filtro.temTermo()
                            || e.razaoSocial().toLowerCase().contains(filtro.termo().toLowerCase()))
                    .toList();
            return PaginaEmpresas.de(filtradas, filtro.pagina(), filtro.tamanho(), filtradas.size());
        }

        @Override
        public ResumoEmpresas resumo() {
            long total = dados.size();
            long ativas = dados.values().stream().filter(e -> e.status() == StatusEmpresa.ATIVA).count();
            return new ResumoEmpresas(total, ativas, total - ativas, ativas, total,
                    dados.values().stream().mapToLong(e -> e.representantes().size()).sum(),
                    BigDecimal.ZERO, List.of(), List.of());
        }
    }

    /** Fake de {@link CnaeRepositoryPort} pre-carregado com alguns CNAEs de teste. */
    static final class Cnaes implements CnaeRepositoryPort {

        private final Map<String, Cnae> dados = new LinkedHashMap<>();

        Cnaes(Cnae... iniciais) {
            for (Cnae cnae : iniciais) {
                dados.put(cnae.codigo(), cnae);
            }
        }

        @Override
        public long salvarTodos(Collection<Cnae> cnaes) {
            cnaes.forEach(c -> dados.put(c.codigo(), c));
            return cnaes.size();
        }

        @Override
        public Optional<Cnae> porCodigo(String codigo) {
            return Optional.ofNullable(dados.get(AtividadeEconomica.normalizarCodigo(codigo)));
        }

        @Override
        public List<Cnae> porCodigos(Collection<String> codigos) {
            return codigos.stream()
                    .map(AtividadeEconomica::normalizarCodigo)
                    .map(dados::get)
                    .filter(java.util.Objects::nonNull)
                    .toList();
        }

        @Override
        public List<Cnae> buscar(String termo, int limite) {
            return dados.values().stream()
                    .filter(c -> c.descricao().toLowerCase().contains(termo.toLowerCase())
                            || c.codigo().startsWith(termo))
                    .limit(limite)
                    .toList();
        }

        @Override
        public long contar() {
            return dados.size();
        }
    }
}
