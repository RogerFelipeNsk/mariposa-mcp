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
        Telefone t = Telefone.de("(11) 00000-0000");
        assertThat(t.ddd()).isEqualTo("11");
        assertThat(t.numero()).isEqualTo("000000000");
        assertThat(t.formatado()).isEqualTo("(11) 00000-0000");
        assertThat(t.ehCelular()).isTrue();
    }

    @Test
    @DisplayName("descarta o codigo do pais quando presente")
    void removeCodigoDoPais() {
        assertThat(Telefone.de("5511000000000").completo()).isEqualTo("11000000000");
    }

    @Test
    @DisplayName("aceita fixo de 8 digitos")
    void aceitaFixo() {
        Telefone t = Telefone.de("1100000000");
        assertThat(t.ehCelular()).isFalse();
        assertThat(t.formatado()).isEqualTo("(11) 0000-0000");
    }

    @Test
    void rejeitaNumeroCurto() {
        assertThatThrownBy(() -> Telefone.de("1199")).isInstanceOf(ValidacaoException.class);
    }
}
