
package br.com.fincore.movimentacoes.infrastructure;

import br.com.fincore.movimentacoes.domain.Transferencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface TransferenciaRepository
        extends JpaRepository<Transferencia, Long> {

    List<Transferencia> findByContaOrigemId(
            Long contaOrigemId);

    List<Transferencia> findByContaDestinoId(
            Long contaDestinoId);

    List<Transferencia> findByDataTransferenciaBetween(
            LocalDate dataInicio,
            LocalDate dataFim);

    List<Transferencia>
    findByContaOrigemIdAndDataTransferenciaBetween(
            Long contaOrigemId,
            LocalDate dataInicio,
            LocalDate dataFim);

    List<Transferencia>
    findByContaDestinoIdAndDataTransferenciaBetween(
            Long contaDestinoId,
            LocalDate dataInicio,
            LocalDate dataFim);
}
