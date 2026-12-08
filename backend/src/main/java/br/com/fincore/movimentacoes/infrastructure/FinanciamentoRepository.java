package br.com.fincore.movimentacoes.infrastructure;

import br.com.fincore.movimentacoes.domain.Financiamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FinanciamentoRepository extends JpaRepository<Financiamento, Long> {
    Optional<Financiamento> findByChaveOperacao(UUID chaveOperacao);
}
