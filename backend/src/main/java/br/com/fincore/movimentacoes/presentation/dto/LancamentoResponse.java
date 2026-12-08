package br.com.fincore.movimentacoes.presentation.dto;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.application.RegistroLancamento;
import br.com.fincore.movimentacoes.domain.StatusLancamento;
import br.com.fincore.movimentacoes.domain.TipoLancamento;
import java.time.LocalDate;

public record LancamentoResponse(Long id, TipoLancamento tipo, StatusLancamento status, ContextoFinanceiro contexto,
                                 String descricao, Long categoriaId, String categoria, Long contaId, String conta,
                                 String valorPrevisto, LocalDate dataCompetencia, LocalDate dataVencimento,
                                 String valorLiquidado, LocalDate dataLiquidacao, boolean obrigacaoGerenciada) {

    public static LancamentoResponse de(RegistroLancamento registro) {
        return new LancamentoResponse(registro.id(), registro.tipo(), registro.status(), registro.contexto(),
                registro.descricao(), registro.categoriaId(), registro.categoria(), registro.contaId(), registro.conta(),
                registro.valorPrevisto().toPlainString(), registro.dataCompetencia(), registro.dataVencimento(),
                registro.valorLiquidado() == null ? null : registro.valorLiquidado().toPlainString(),
                registro.dataLiquidacao(), registro.obrigacaoGerenciada());
    }
}
