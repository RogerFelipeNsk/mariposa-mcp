package br.com.mariposa.application.service;

import br.com.mariposa.application.port.in.ConsultarCnaeUseCase;
import br.com.mariposa.application.port.in.SincronizarCnaesUseCase;
import br.com.mariposa.application.port.out.CatalogoCnaeExternoPort;
import br.com.mariposa.application.port.out.CnaeRepositoryPort;
import br.com.mariposa.application.port.out.SnapshotCnaePort;
import br.com.mariposa.domain.exception.CnaeNaoEncontradoException;
import br.com.mariposa.domain.exception.ConsultaExternaException;
import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.cnae.Cnae;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Orquestra o catalogo de CNAEs.
 *
 * <p>Regra central do projeto: <b>o cadastro de empresas nunca chama a API externa</b>.
 * A API Lista CNAE e consultada uma unica vez (ou sob demanda, num endpoint
 * administrativo), o resultado e replicado no MongoDB e todo o resto do sistema
 * le do catalogo local.
 */
public class CnaeService implements ConsultarCnaeUseCase, SincronizarCnaesUseCase {

    private static final int LIMITE_MAXIMO = 100;

    private final CnaeRepositoryPort repositorio;
    private final CatalogoCnaeExternoPort catalogoExterno;
    private final SnapshotCnaePort snapshot;

    public CnaeService(
            CnaeRepositoryPort repositorio,
            CatalogoCnaeExternoPort catalogoExterno,
            SnapshotCnaePort snapshot) {
        this.repositorio = Objects.requireNonNull(repositorio);
        this.catalogoExterno = Objects.requireNonNull(catalogoExterno);
        this.snapshot = Objects.requireNonNull(snapshot);
    }

    // ---------------------------------------------------------------- consulta

    @Override
    public List<Cnae> buscar(String termo, int limite) {
        int limiteEfetivo = limite <= 0 ? 20 : Math.min(limite, LIMITE_MAXIMO);
        return repositorio.buscar(termo == null ? "" : termo.trim(), limiteEfetivo);
    }

    @Override
    public Cnae porCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new ValidacaoException("Informe o codigo do CNAE");
        }
        return repositorio.porCodigo(codigo)
                .orElseThrow(() -> new CnaeNaoEncontradoException(codigo));
    }

    @Override
    public long total() {
        return repositorio.contar();
    }

    // ------------------------------------------------------------ sincronizacao

    @Override
    public Resultado sincronizarDaApiExterna() {
        List<Cnae> cnaes = catalogoExterno.buscarTodos();
        if (cnaes.isEmpty()) {
            throw new ConsultaExternaException("A API Lista CNAE devolveu um catalogo vazio");
        }
        long gravados = repositorio.salvarTodos(cnaes);
        return new Resultado("API_EXTERNA", gravados, repositorio.contar(), Instant.now());
    }

    @Override
    public Resultado sincronizarDoArquivoLocal() {
        List<Cnae> cnaes = snapshot.carregar();
        if (cnaes.isEmpty()) {
            throw new ConsultaExternaException("O snapshot local de CNAEs esta vazio");
        }
        long gravados = repositorio.salvarTodos(cnaes);
        return new Resultado("ARQUIVO_LOCAL", gravados, repositorio.contar(), Instant.now());
    }

    @Override
    public Resultado garantirCatalogoPovoado() {
        long total = repositorio.contar();
        if (total > 0) {
            return Resultado.jaPovoado(total);
        }
        // Preferimos o snapshot: e deterministico, offline e nao gasta creditos da API.
        return sincronizarDoArquivoLocal();
    }
}
