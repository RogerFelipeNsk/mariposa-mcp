package br.com.mariposa.domain.model.empresa;

import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.vo.Cep;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Endereco completo da empresa. E um Value Object: nao tem identidade propria,
 * vive dentro do agregado {@link Empresa}.
 */
public record Endereco(
        String tipoLogradouro,
        String logradouro,
        String numero,
        String complemento,
        String bairro,
        Cep cep,
        String municipio,
        String uf,
        String codigoMunicipio) {

    public Endereco {
        logradouro = exigir(logradouro, "Logradouro");
        numero = (numero == null || numero.isBlank()) ? "S/N" : numero.trim();
        bairro = exigir(bairro, "Bairro");
        municipio = exigir(municipio, "Municipio");
        uf = exigirUf(uf);
        tipoLogradouro = normalizar(tipoLogradouro);
        complemento = normalizar(complemento);
        codigoMunicipio = normalizar(codigoMunicipio);
        if (cep == null) {
            throw new ValidacaoException("CEP e obrigatorio no endereco");
        }
    }

    /** Uma linha legivel: "AVENIDA Minas Gerais, 649 - Estados, Indaial/SC - 89086-823". */
    public String linhaUnica() {
        String rua = Stream.of(tipoLogradouro, logradouro)
                .filter(p -> p != null && !p.isBlank())
                .reduce((a, b) -> a + " " + b)
                .orElse("");
        StringBuilder sb = new StringBuilder(rua).append(", ").append(numero);
        if (complemento != null && !complemento.isBlank()) {
            sb.append(" - ").append(complemento);
        }
        sb.append(" - ").append(bairro)
          .append(", ").append(municipio).append("/").append(uf)
          .append(" - ").append(cep.formatado());
        return sb.toString();
    }

    private static String exigir(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new ValidacaoException(campo + " e obrigatorio no endereco");
        }
        return valor.trim();
    }

    private static String exigirUf(String uf) {
        if (uf == null || uf.isBlank()) {
            throw new ValidacaoException("UF e obrigatoria no endereco");
        }
        String normalizada = uf.trim().toUpperCase(Locale.ROOT);
        if (normalizada.length() != 2) {
            throw new ValidacaoException("UF deve ter 2 letras: " + uf);
        }
        return normalizada;
    }

    private static String normalizar(String valor) {
        return valor == null ? null : valor.trim();
    }
}
