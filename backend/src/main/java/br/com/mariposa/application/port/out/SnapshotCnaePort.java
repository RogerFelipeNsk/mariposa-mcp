package br.com.mariposa.application.port.out;

import br.com.mariposa.domain.model.cnae.Cnae;
import java.util.List;

/**
 * Porta de saida para o snapshot versionado do catalogo de CNAEs
 * ({@code resources/data/cnaes.json}). Ler arquivo tambem e I/O, entao tambem
 * merece uma porta -- o servico continua testavel sem tocar em disco.
 */
public interface SnapshotCnaePort {

    List<Cnae> carregar();
}
