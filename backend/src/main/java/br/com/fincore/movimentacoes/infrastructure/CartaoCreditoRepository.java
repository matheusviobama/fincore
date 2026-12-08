package br.com.fincore.movimentacoes.infrastructure;

import br.com.fincore.movimentacoes.domain.CartaoCredito;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CartaoCreditoRepository extends JpaRepository<CartaoCredito, Long> {
    List<CartaoCredito> findAllByOrderByIdentificacaoAscIdAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CartaoCredito c where c.id = :id")
    Optional<CartaoCredito> bloquearPorId(Long id);
}
