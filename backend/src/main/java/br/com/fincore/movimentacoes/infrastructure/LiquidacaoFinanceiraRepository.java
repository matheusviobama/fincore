
package br.com.fincore.movimentacoes.infrastructure;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.domain.LiquidacaoFinanceira;
import br.com.fincore.movimentacoes.domain.TipoLancamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LiquidacaoFinanceiraRepository
        extends JpaRepository<LiquidacaoFinanceira, Long> {

    Optional<LiquidacaoFinanceira> findByLancamentoId(
            Long lancamentoId);

    boolean existsByLancamentoId(
            Long lancamentoId);

    List<LiquidacaoFinanceira> findByContaId(
            Long contaId);

    List<LiquidacaoFinanceira> findByDataLiquidacaoBetween(
            LocalDate dataInicio,
            LocalDate dataFim);

    List<LiquidacaoFinanceira>
    findByLancamentoContextoAndDataLiquidacaoBetween(
            ContextoFinanceiro contexto,
            LocalDate dataInicio,
            LocalDate dataFim);

    List<LiquidacaoFinanceira>
    findByLancamentoTipoAndDataLiquidacaoBetween(
            TipoLancamento tipo,
            LocalDate dataInicio,
            LocalDate dataFim);
}
