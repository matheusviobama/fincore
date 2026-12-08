
package br.com.fincore.movimentacoes.domain;

import br.com.fincore.cadastros.domain.ContaFinanceira;
import jakarta.persistence.*;
import br.com.fincore.shared.domain.ValorMonetario;
import java.util.Objects;
import java.util.UUID;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "transferencia")
public class Transferencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chave_operacao", updatable = false)
    private UUID chaveOperacao;

    public Transferencia(UUID chaveOperacao, ContaFinanceira origem, ContaFinanceira destino,
                         String descricao, BigDecimal valor, LocalDate data) {
        this(origem, destino, descricao, valor, data, null);
        this.chaveOperacao = Objects.requireNonNull(chaveOperacao);
    }

    public Long getId() {
        return id;
    }

    public ContaFinanceira getContaOrigem() {
        return contaOrigem;
    }

    public ContaFinanceira getContaDestino() {
        return contaDestino;
    }

    public String getDescricao() {
        return descricao;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDate getDataTransferencia() {
        return dataTransferencia;
    }

    public String getObservacao() {
        return observacao;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_origem_id", nullable = false)
    private ContaFinanceira contaOrigem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_destino_id", nullable = false)
    private ContaFinanceira contaDestino;

    @Column(length = 200)
    private String descricao;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    @Column(name = "data_transferencia", nullable = false)
    private LocalDate dataTransferencia;

    @Column(length = 1000)
    private String observacao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    protected Transferencia() {
    }

    @PrePersist
    private void prePersist() {
        criadoEm = LocalDateTime.now();
    }


    public Transferencia(
            ContaFinanceira contaOrigem,
            ContaFinanceira contaDestino,
            String descricao,
            BigDecimal valor,
            LocalDate dataTransferencia,
            String observacao) {

        Objects.requireNonNull(contaOrigem);
        Objects.requireNonNull(contaDestino);
        Objects.requireNonNull(dataTransferencia);

        if (contaOrigem.getId() == null
                || contaDestino.getId() == null) {
            throw new IllegalArgumentException(
                    "As contas devem estar previamente cadastradas.");
        }

        if (contaOrigem.getId().equals(contaDestino.getId())) {
            throw new IllegalArgumentException(
                    "As contas de origem e destino devem ser diferentes.");
        }

        if (!contaOrigem.isAtivo() || !contaDestino.isAtivo()) {
            throw new IllegalArgumentException(
                    "As contas devem estar ativas.");
        }

        if (descricao != null && descricao.length() > 200) {
            throw new IllegalArgumentException(
                    "A descrição deve possuir até 200 caracteres.");
        }

        if (observacao != null && observacao.length() > 1000) {
            throw new IllegalArgumentException(
                    "A observação deve possuir até 1000 caracteres.");
        }

        this.contaOrigem = contaOrigem;
        this.contaDestino = contaDestino;
        this.descricao = descricao;
        this.valor = ValorMonetario.positivo(valor);
        this.dataTransferencia = dataTransferencia;
        this.observacao = observacao;
    }

}
