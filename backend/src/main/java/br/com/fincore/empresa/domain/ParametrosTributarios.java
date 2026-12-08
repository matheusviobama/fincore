package br.com.fincore.empresa.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public record ParametrosTributarios(Long id, TipoObrigacaoPj tipo, String identificacao, LocalDate inicio,
                                    LocalDate fim, BigDecimal percentual, BigDecimal deducao,
                                    BigDecimal faixaInicial, BigDecimal faixaFinal) {
    public ParametrosTributarios {
        if (tipo == TipoObrigacaoPj.PRO_LABORE || fim.isBefore(inicio)
                || percentual.signum() < 0 || percentual.compareTo(BigDecimal.valueOf(100)) > 0
                || faixaFinal.signum() <= 0 || faixaInicial.compareTo(faixaFinal) > 0) {
            throw new IllegalArgumentException("Parâmetros ou vigência inválidos.");
        }
        if (tipo == TipoObrigacaoPj.INSS && (deducao.signum() != 0 || faixaInicial.signum() != 0)) {
            throw new IllegalArgumentException("Para INSS, informe o teto no limite final e zero nos demais campos de faixa.");
        }
    }

    public BigDecimal estimar(LocalDate mes, BigDecimal base, BigDecimal referencia) {
        if (mes.isBefore(inicio) || mes.isAfter(fim)) {
            throw new IllegalArgumentException("Os parâmetros não estão vigentes para a competência.");
        }
        var taxa = percentual.movePointLeft(2);
        if (tipo == TipoObrigacaoPj.INSS) {
            // A referência é a base já utilizada no mesmo mês em outras fontes.
            var disponivel = faixaFinal.subtract(referencia).max(BigDecimal.ZERO);
            return base.min(disponivel).multiply(taxa).setScale(2, RoundingMode.HALF_UP);
        }
        if (referencia.signum() <= 0 || referencia.compareTo(faixaInicial) < 0
                || referencia.compareTo(faixaFinal) > 0) {
            throw new IllegalArgumentException("Informe uma RBT12 positiva, dentro da faixa configurada.");
        }
        var numerador = referencia.multiply(taxa).subtract(deducao);
        if (numerador.signum() < 0) {
            throw new IllegalArgumentException("A dedução supera a alíquota nominal aplicada à RBT12.");
        }
        return base.multiply(numerador).divide(referencia, 2, RoundingMode.HALF_UP);
    }
}
