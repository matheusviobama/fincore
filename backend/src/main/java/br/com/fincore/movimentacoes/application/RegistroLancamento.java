package br.com.fincore.movimentacoes.application;

import br.com.fincore.movimentacoes.domain.LancamentoFinanceiro;
import br.com.fincore.movimentacoes.domain.LiquidacaoFinanceira;
import br.com.fincore.cadastros.domain.ContaFinanceira;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.domain.StatusLancamento;
import br.com.fincore.movimentacoes.domain.TipoLancamento;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RegistroLancamento(Long id, TipoLancamento tipo, StatusLancamento status, ContextoFinanceiro contexto,
                                 String descricao, Long categoriaId, String categoria, Long contaId, String conta,
                                 BigDecimal valorPrevisto, LocalDate dataCompetencia, LocalDate dataVencimento,
                                 BigDecimal valorLiquidado, LocalDate dataLiquidacao, boolean obrigacaoGerenciada) {

    public RegistroLancamento(LancamentoFinanceiro lancamento, LiquidacaoFinanceira liquidacao) {
        this(lancamento, liquidacao, lancamento.getConta() != null ? lancamento.getConta()
                : liquidacao == null ? null : liquidacao.getConta());
    }

    private RegistroLancamento(LancamentoFinanceiro l, LiquidacaoFinanceira liquidacao, ContaFinanceira conta) {
        this(l.getId(), l.getTipo(), l.getStatus(), l.getContexto(), l.getDescricao(),
                l.getCategoria().getId(), l.getCategoria().getNome(),
                conta == null ? null : conta.getId(), conta == null ? null : conta.getNome(),
                l.getValorPrevisto(), l.getDataCompetencia(), l.getDataVencimento(),
                liquidacao == null ? null : liquidacao.getValor(),
                liquidacao == null ? null : liquidacao.getDataLiquidacao(), l.isObrigacaoGerenciada());
    }
}
