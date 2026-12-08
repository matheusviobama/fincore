package br.com.fincore.movimentacoes.presentation.dto;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.application.LancamentoService;
import br.com.fincore.movimentacoes.domain.TipoLancamento;
import jakarta.validation.constraints.*;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LancamentoRequest(TipoLancamento tipo, @NotBlank @Size(max = 200) String descricao,
                                @NotNull ContextoFinanceiro contexto, @NotNull @Positive Long categoriaId,
                                @NotNull @Positive Long contaId, @NotNull JsonNode valorPrevisto,
                                @NotNull LocalDate dataCompetencia, LocalDate dataVencimento) {

    public LancamentoService.Dados dados() {
        return new LancamentoService.Dados(descricao, contexto, categoriaId, contaId, decimal(valorPrevisto),
                dataCompetencia, dataVencimento);
    }

    static BigDecimal decimal(JsonNode valor) {
        if (!valor.isTextual() || !valor.stringValue().matches("[0-9]{1,17}(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Informe o valor como uma string decimal válida.");
        }
        return new BigDecimal(valor.stringValue());
    }
}
