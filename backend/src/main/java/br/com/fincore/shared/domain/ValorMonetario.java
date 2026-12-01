
package br.com.fincore.shared.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class ValorMonetario {

    private ValorMonetario() {
    }

    public static BigDecimal normalizar(BigDecimal valor) {

        if (valor == null) {
            throw new IllegalArgumentException(
                    "O valor monetário é obrigatório.");
        }

        BigDecimal resultado;

        try {
            resultado = valor.setScale(
                    2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "O valor deve possuir até duas casas decimais.", e);
        }

        if (resultado.precision() > 19) {
            throw new IllegalArgumentException(
                    "O valor excede o limite monetário permitido.");
        }

        return resultado;
    }

    public static BigDecimal positivo(BigDecimal valor) {

        BigDecimal resultado = normalizar(valor);

        if (resultado.signum() <= 0) {
            throw new IllegalArgumentException(
                    "O valor deve ser maior que zero.");
        }

        return resultado;
    }
}
