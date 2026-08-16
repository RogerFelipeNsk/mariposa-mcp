package br.com.mariposa.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.mariposa.domain.exception.ValidacaoException;
import br.com.mariposa.domain.model.vo.Telefone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Telefone (Value Object)")
class TelefoneTest {

    @Test
    @DisplayName("aceita entrada com mascara e separa DDD do numero")
    void aceitaComMascara() {
        Telefone t = Telefone.de("(47) 99999-8888");
        assertThat(t.ddd()).isEqualTo("47");
        assertThat(t.numero()).isEqualTo("999998888");
        assertThat(t.formatado()).isEqualTo("(47) 99999-8888");
        assertThat(t.ehCelular()).isTrue();
    }

    @Test
    @DisplayName("descarta o codigo do pais quando presente")
    void removeCodigoDoPais() {
        assertThat(Telefone.de("5547999998888").completo()).isEqualTo("47999998888");
    }

    @Test
    @DisplayName("aceita fixo de 8 digitos")
    void aceitaFixo() {
        Telefone t = Telefone.de("4733334444");
        assertThat(t.ehCelular()).isFalse();
        assertThat(t.formatado()).isEqualTo("(47) 3333-4444");
    }

    @Test
    void rejeitaNumeroCurto() {
        assertThatThrownBy(() -> Telefone.de("4799")).isInstanceOf(ValidacaoException.class);
    }
}
