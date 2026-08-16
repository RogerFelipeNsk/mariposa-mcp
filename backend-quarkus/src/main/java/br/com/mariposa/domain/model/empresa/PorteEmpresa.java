package br.com.mariposa.domain.model.empresa;

import java.util.Locale;

/** Porte da empresa conforme classificacao da Receita Federal. */
public enum PorteEmpresa {
    MEI("Microempreendedor Individual (MEI)"),
    ME("Microempresa (ME)"),
    EPP("Empresa de Pequeno Porte (EPP)"),
    DEMAIS("Demais"),
    NAO_INFORMADO("Nao informado");

    private final String descricao;

    PorteEmpresa(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }

    /**
     * Aceita tanto o nome do enum ("ME", vindo do nosso proprio frontend) quanto o
     * texto livre da Open CNPJ ("Microempresa (ME)", "Demais").
     *
     * <p>A ordem importa: primeiro tentamos o nome exato, senao "ME" cairia no
     * teste de "MEI" ou passaria direto para NAO_INFORMADO.
     */
    public static PorteEmpresa de(String valor) {
        if (valor == null || valor.isBlank()) {
            return NAO_INFORMADO;
        }
        String texto = valor.trim().toUpperCase(Locale.ROOT);
        for (PorteEmpresa porte : values()) {
            if (porte.name().equals(texto)) {
                return porte;
            }
        }
        if (texto.contains("MEI") || texto.contains("MICROEMPREENDEDOR")) {
            return MEI;
        }
        if (texto.contains("(ME)") || texto.contains("MICROEMPRESA")) {
            return ME;
        }
        if (texto.contains("EPP") || texto.contains("PEQUENO PORTE")) {
            return EPP;
        }
        if (texto.contains("DEMAIS")) {
            return DEMAIS;
        }
        return NAO_INFORMADO;
    }
}
