package br.com.mariposa.application.query;

import br.com.mariposa.domain.model.empresa.StatusEmpresa;
import java.util.Locale;

/**
 * Criterios de listagem. E um objeto de aplicacao (nao de dominio): descreve uma
 * consulta, nao uma regra de negocio.
 *
 * @param termo       busca livre em razao social, nome fantasia e CNPJ (opcional)
 * @param status      filtra por ATIVA/INATIVA (opcional)
 * @param uf          filtra por unidade federativa (opcional)
 * @param cnae        filtra por codigo CNAE presente nas atividades (opcional)
 * @param pagina      indice da pagina, base zero
 * @param tamanho     itens por pagina (1..200)
 * @param ordenarPor  campo de ordenacao: razaoSocial | criadoEm | atualizadoEm | cnpj
 * @param ascendente  direcao da ordenacao
 */
public record FiltroEmpresas(
        String termo,
        StatusEmpresa status,
        String uf,
        String cnae,
        int pagina,
        int tamanho,
        String ordenarPor,
        boolean ascendente) {

    private static final int TAMANHO_MAXIMO = 200;

    public FiltroEmpresas {
        termo = (termo == null || termo.isBlank()) ? null : termo.trim();
        uf = (uf == null || uf.isBlank()) ? null : uf.trim().toUpperCase(Locale.ROOT);
        cnae = (cnae == null || cnae.isBlank()) ? null : cnae.replaceAll("\\D", "");
        pagina = Math.max(pagina, 0);
        tamanho = tamanho <= 0 ? 20 : Math.min(tamanho, TAMANHO_MAXIMO);
        ordenarPor = (ordenarPor == null || ordenarPor.isBlank()) ? "criadoEm" : ordenarPor.trim();
    }

    public static FiltroEmpresas padrao() {
        return new FiltroEmpresas(null, null, null, null, 0, 20, "criadoEm", false);
    }

    public boolean temTermo() {
        return termo != null;
    }
}
