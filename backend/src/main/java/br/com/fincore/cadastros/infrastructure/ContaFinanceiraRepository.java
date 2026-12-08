
package br.com.fincore.cadastros.infrastructure;

import br.com.fincore.cadastros.domain.ContaFinanceira;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

import java.util.List;

public interface ContaFinanceiraRepository
        extends JpaRepository<ContaFinanceira, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ContaFinanceira c where c.id = :id")
    java.util.Optional<ContaFinanceira> bloquearPorId(Long id);

    List<ContaFinanceira> findByAtivoTrue();

    List<ContaFinanceira> findByContextoAndAtivoTrue(
            ContextoFinanceiro contexto);

    boolean existsByNomeIgnoreCaseAndContexto(
            String nome,
            ContextoFinanceiro contexto);

    boolean existsByNomeIgnoreCaseAndContextoAndIdNot(
            String nome,
            ContextoFinanceiro contexto,
            Long id);

    List<ContaFinanceira> findAllByOrderByNomeAsc();

    List<ContaFinanceira> findByContextoOrderByNomeAsc(
            ContextoFinanceiro contexto);

    List<ContaFinanceira> findByAtivoOrderByNomeAsc(
            boolean ativo);

    List<ContaFinanceira> findByContextoAndAtivoOrderByNomeAsc(
            ContextoFinanceiro contexto,
            boolean ativo);
}
