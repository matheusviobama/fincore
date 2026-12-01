
package br.com.fincore.cadastros.infrastructure;

import br.com.fincore.cadastros.domain.ContaFinanceira;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContaFinanceiraRepository
        extends JpaRepository<ContaFinanceira, Long> {

    List<ContaFinanceira> findByAtivoTrue();

    List<ContaFinanceira> findByContextoAndAtivoTrue(
            ContextoFinanceiro contexto);

    boolean existsByNomeIgnoreCaseAndContexto(
            String nome, ContextoFinanceiro contexto);

}
