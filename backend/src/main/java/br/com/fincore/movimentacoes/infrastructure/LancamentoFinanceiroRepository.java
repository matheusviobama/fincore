
package br.com.fincore.movimentacoes.infrastructure;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.domain.LancamentoFinanceiro;
import br.com.fincore.movimentacoes.domain.StatusLancamento;
import br.com.fincore.movimentacoes.domain.TipoLancamento;
import br.com.fincore.movimentacoes.application.RegistroLancamento;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LancamentoFinanceiroRepository
        extends JpaRepository<LancamentoFinanceiro, Long> {

    String REGISTROS = """
            select new br.com.fincore.movimentacoes.application.RegistroLancamento(
                l.id, l.tipo, l.status, l.contexto, l.descricao, categoria.id, categoria.nome,
                coalesce(conta.id, contaLiquidacao.id), coalesce(conta.nome, contaLiquidacao.nome),
                l.valorPrevisto, l.dataCompetencia, l.dataVencimento, q.valor, q.dataLiquidacao, l.obrigacaoGerenciada)
            from LancamentoFinanceiro l
            join l.categoria categoria
            left join l.conta conta
            left join LiquidacaoFinanceira q on q.lancamento = l
            left join q.conta contaLiquidacao
            """;

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LancamentoFinanceiro l where l.id = :id")
    Optional<LancamentoFinanceiro> bloquearPorId(Long id);

    @Query(REGISTROS + """
            where (:contexto is null or l.contexto = :contexto)
              and (l.dataCompetencia between :inicio and :fim
                   or l.dataVencimento between :inicio and :fim
                   or q.dataLiquidacao between :inicio and :fim)
            order by l.id
            """)
    List<RegistroLancamento> consultarPeriodo(ContextoFinanceiro contexto, LocalDate inicio, LocalDate fim);

    @Query(REGISTROS + """
            where l.status = br.com.fincore.movimentacoes.domain.StatusLancamento.PENDENTE
              and (:contexto is null or l.contexto = :contexto)
            order by l.dataVencimento nulls last, l.id
            """)
    List<RegistroLancamento> consultarPendentes(ContextoFinanceiro contexto);

    @Query(REGISTROS + " where l.id in :ids")
    List<RegistroLancamento> buscarRegistros(List<Long> ids);

    @Query(REGISTROS + " where l.id = :id")
    Optional<RegistroLancamento> buscarRegistro(Long id);

    @Query(REGISTROS + """
            where (:tipo is null or l.tipo = :tipo)
              and (:contexto is null or l.contexto = :contexto)
              and (:categoriaId is null or categoria.id = :categoriaId)
              and (:contaId is null or coalesce(conta.id, contaLiquidacao.id) = :contaId)
              and (:status is null or l.status = :status)
              and (:inicio is null or l.dataVencimento >= :inicio)
              and (:fim is null or l.dataVencimento <= :fim)
              and (:descricao is null or locate(lower(:descricao), lower(l.descricao)) > 0)
            order by l.dataVencimento desc nulls last, l.id desc
            """)
    List<RegistroLancamento> filtrar(
            TipoLancamento tipo, ContextoFinanceiro contexto, Long categoriaId, Long contaId,
            StatusLancamento status, LocalDate inicio, LocalDate fim, String descricao);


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
