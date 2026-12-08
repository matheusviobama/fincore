
package br.com.fincore.movimentacoes.infrastructure;

import br.com.fincore.movimentacoes.domain.Transferencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransferenciaRepository
        extends JpaRepository<Transferencia, Long> {

    Optional<Transferencia> findByChaveOperacao(UUID chaveOperacao);

    @Query("""
            select t from Transferencia t join fetch t.contaOrigem o join fetch t.contaDestino d
            where (:origem is null or o.id = :origem)
              and (:destino is null or d.id = :destino)
              and (:inicio is null or t.dataTransferencia >= :inicio)
              and (:fim is null or t.dataTransferencia <= :fim)
            order by t.dataTransferencia desc, t.id desc
            """)
    List<Transferencia> filtrar(Long origem, Long destino, LocalDate inicio, LocalDate fim);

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
