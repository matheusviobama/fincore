package br.com.fincore.movimentacoes.infrastructure;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.domain.ObrigacaoFinanceira;
import br.com.fincore.movimentacoes.domain.StatusLancamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface ObrigacaoFinanceiraRepository extends JpaRepository<ObrigacaoFinanceira, Long> {
    boolean existsByCartaoIdAndMesReferencia(Long cartaoId, LocalDate mesReferencia);

    @Query("""
            select o from ObrigacaoFinanceira o
            join fetch o.lancamento l
            left join fetch o.cartao
            left join fetch o.financiamento
            where (:contexto is null or l.contexto = :contexto)
              and (:status is null or l.status = :status)
              and (:financiamentoId is null or o.financiamento.id = :financiamentoId)
            order by l.dataVencimento, o.id
            """)
    List<ObrigacaoFinanceira> listar(ContextoFinanceiro contexto, StatusLancamento status, Long financiamentoId);
}
