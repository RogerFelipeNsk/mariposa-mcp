package br.com.mariposa.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.vo.Cnpj;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Cnpj (Value Object)")
class CnpjTest {

    @Test
    @DisplayName("aceita CNPJ valido com ou sem mascara e normaliza para 14 digitos")
    void normalizaEntrada() {
        assertThat(Cnpj.de("53.291.228/0001-44").valor()).isEqualTo("53291228000144");
        assertThat(Cnpj.de("53291228000144").valor()).isEqualTo("53291228000144");
    }

    @Test
    @DisplayName("formata para exibicao")
    void formata() {
        assertThat(Cnpj.de("53291228000144").formatado()).isEqualTo("53.291.228/0001-44");
    }

    @Test
    @DisplayName("identifica matriz pela ordem 0001")
    void identificaMatriz() {
        assertThat(Cnpj.de("53291228000144").ehMatriz()).isTrue();
    }

    @ParameterizedTest(name = "\"{0}\" e invalido")
    @ValueSource(strings = {
            "53291228000145",   // digito verificador errado
            "11111111111111",   // todos os digitos iguais
            "5329122800014",    // curto demais
            "532912280001444",  // longo demais
            ""
    })
    @DisplayName("rejeita CNPJ invalido")
    void rejeitaInvalido(String valor) {
        assertThatThrownBy(() -> Cnpj.de(valor)).isInstanceOf(ValidacaoException.class);
    }

    @Test
    @DisplayName("ehValido nao lanca excecao")
    void ehValidoNaoLanca() {
        assertThat(Cnpj.ehValido("53291228000144")).isTrue();
        assertThat(Cnpj.ehValido("nao-e-cnpj")).isFalse();
    }
}
