package br.com.fincore.movimentacoes.application;

import br.com.fincore.movimentacoes.domain.StatusLancamento;

import java.math.BigDecimal;
import java.util.List;

public record ResumoLancamentos(List<RegistroLancamento> registros, BigDecimal previsto,
                                BigDecimal liquidado, BigDecimal pendente) {
    public static ResumoLancamentos de(List<RegistroLancamento> registros) {
        BigDecimal previsto = BigDecimal.ZERO.setScale(2);
        BigDecimal liquidado = previsto;
        BigDecimal pendente = previsto;

        for (var registro : registros) {
            if (registro.status() == StatusLancamento.PENDENTE) {
                pendente = pendente.add(registro.valorPrevisto());
                previsto = previsto.add(registro.valorPrevisto());
            } else if (registro.status() == StatusLancamento.LIQUIDADO) {
                previsto = previsto.add(registro.valorPrevisto());
                if (registro.valorLiquidado() != null) {
                    liquidado = liquidado.add(registro.valorLiquidado());
                }
            }
        }
        return new ResumoLancamentos(registros, previsto, liquidado, pendente);
    }
}
