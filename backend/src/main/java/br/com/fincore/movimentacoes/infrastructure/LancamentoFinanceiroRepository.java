
package br.com.fincore.movimentacoes.infrastructure;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.domain.LancamentoFinanceiro;
import br.com.fincore.movimentacoes.domain.StatusLancamento;
import br.com.fincore.movimentacoes.domain.TipoLancamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface LancamentoFinanceiroRepository
        extends JpaRepository<LancamentoFinanceiro, Long> {

    List<LancamentoFinanceiro> findByContexto(
            ContextoFinanceiro contexto);

    List<LancamentoFinanceiro> findByTipo(
            TipoLancamento tipo);

    List<LancamentoFinanceiro> findByStatus(
            StatusLancamento status);

    List<LancamentoFinanceiro> findByContextoAndTipo(
            ContextoFinanceiro contexto,
            TipoLancamento tipo);

    List<LancamentoFinanceiro> findByContextoAndStatus(
            ContextoFinanceiro contexto,
            StatusLancamento status);

    List<LancamentoFinanceiro> findByStatusAndDataVencimentoBefore(
            StatusLancamento status,
            LocalDate dataReferencia);

    List<LancamentoFinanceiro> findByDataCompetenciaBetween(
            LocalDate dataInicio,
            LocalDate dataFim);
}
