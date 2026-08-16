package br.com.mariposa.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.vo.Cpf;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Cpf (Value Object)")
class CpfTest {

    @Test
    void aceitaCpfValido() {
        assertThat(Cpf.de("123.456.789-09").valor()).isEqualTo("12345678909");
        assertThat(Cpf.de("12345678909").formatado()).isEqualTo("123.456.789-09");
    }

    @Test
    @DisplayName("mascara o CPF para exibicao publica")
    void mascara() {
        assertThat(Cpf.de("12345678909").mascarado()).isEqualTo("***.456.789-**");
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345678900", "00000000000", "123456789", ""})
    void rejeitaInvalido(String valor) {
        assertThatThrownBy(() -> Cpf.de(valor)).isInstanceOf(ValidacaoException.class);
    }
}
