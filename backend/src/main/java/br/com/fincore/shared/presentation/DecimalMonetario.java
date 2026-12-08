package br.com.fincore.shared.presentation;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;

public final class DecimalMonetario {

    private DecimalMonetario() {}

    public static BigDecimal ler(JsonNode valor) {
        if (valor == null || !valor.isTextual() || !valor.stringValue().matches("[0-9]{1,17}(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Informe o valor como uma string decimal válida.");
        }
        return new BigDecimal(valor.stringValue());
    }
}
