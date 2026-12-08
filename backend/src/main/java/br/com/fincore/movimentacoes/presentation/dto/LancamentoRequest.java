package br.com.fincore.movimentacoes.presentation.dto;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.application.LancamentoService;
import br.com.fincore.movimentacoes.domain.TipoLancamento;
import jakarta.validation.constraints.*;
import tools.jackson.databind.JsonNode;

import br.com.fincore.shared.presentation.DecimalMonetario;
import java.time.LocalDate;

public record LancamentoRequest(TipoLancamento tipo, @NotBlank @Size(max = 200) String descricao,
                                @NotNull ContextoFinanceiro contexto, @NotNull @Positive Long categoriaId,
                                @NotNull @Positive Long contaId, @NotNull JsonNode valorPrevisto,
                                @NotNull LocalDate dataCompetencia, LocalDate dataVencimento) {

    public LancamentoService.Dados dados() {
        return new LancamentoService.Dados(descricao, contexto, categoriaId, contaId, DecimalMonetario.ler(valorPrevisto),
                dataCompetencia, dataVencimento);
    }
}
