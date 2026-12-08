package br.com.fincore.movimentacoes.presentation.dto;

import br.com.fincore.movimentacoes.application.TransferenciaService;
import br.com.fincore.shared.presentation.DecimalMonetario;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;

public record TransferenciaRequest(@NotNull @Positive Long origemId, @NotNull @Positive Long destinoId,
                                   @Size(max = 200) String descricao, @NotNull JsonNode valor,
                                   @NotNull LocalDate dataTransferencia) {
    public TransferenciaService.Dados dados() {
        return new TransferenciaService.Dados(origemId, destinoId, descricao, DecimalMonetario.ler(valor), dataTransferencia);
    }
}
