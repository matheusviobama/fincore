package br.com.fincore.movimentacoes.presentation.dto;

import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LiquidacaoRequest(@NotNull JsonNode valor, @NotNull LocalDate dataLiquidacao) {
    public BigDecimal valorDecimal() {
        return LancamentoRequest.decimal(valor);
    }
}
