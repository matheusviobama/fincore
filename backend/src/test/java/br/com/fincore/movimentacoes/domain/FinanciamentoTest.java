package br.com.fincore.movimentacoes.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class FinanciamentoTest {
    private static final LocalDate PRIMEIRO = LocalDate.of(2027, 1, 31);

    @Test
    void preservaCadaDataDoCalendarioInformado() {
        var segundo = LocalDate.of(2027, 2, 28);
        var terceiro = LocalDate.of(2027, 4, 5);
        assertThat(Financiamento.validarVencimentos(3, PRIMEIRO, List.of(segundo, terceiro)))
                .containsExactly(PRIMEIRO, segundo, terceiro);
    }

    @Test
    void rejeitaCalendarioIncompletoRepetidoOuForaDeOrdem() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Financiamento.validarVencimentos(2, PRIMEIRO, List.of()));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Financiamento.validarVencimentos(2, PRIMEIRO, List.of(PRIMEIRO)));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Financiamento.validarVencimentos(2, PRIMEIRO, List.of(PRIMEIRO.minusDays(1))));
    }
}
