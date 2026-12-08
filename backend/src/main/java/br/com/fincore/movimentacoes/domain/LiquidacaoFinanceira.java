
package br.com.fincore.movimentacoes.domain;

import br.com.fincore.cadastros.domain.ContaFinanceira;
import jakarta.persistence.*;
import br.com.fincore.shared.domain.ValorMonetario;
import java.util.Objects;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "liquidacao_financeira")
public class LiquidacaoFinanceira {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public Long getId() {
        return id;
    }

    public LancamentoFinanceiro getLancamento() {
        return lancamento;
    }

    public ContaFinanceira getConta() {
        return conta;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDate getDataLiquidacao() {
        return dataLiquidacao;
    }

    public String getObservacao() {
        return observacao;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lancamento_id",
            nullable = false, unique = true)
    private LancamentoFinanceiro lancamento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_id", nullable = false)
    private ContaFinanceira conta;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    @Column(name = "data_liquidacao", nullable = false)
    private LocalDate dataLiquidacao;

    @Column(length = 1000)
    private String observacao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    protected LiquidacaoFinanceira() {
    }

    @PrePersist
    private void prePersist() {
        criadoEm = LocalDateTime.now();
    }


    public LiquidacaoFinanceira(
            LancamentoFinanceiro lancamento,
            ContaFinanceira conta,
            BigDecimal valor,
            LocalDate dataLiquidacao,
            String observacao) {

        Objects.requireNonNull(lancamento);
        Objects.requireNonNull(conta);
        Objects.requireNonNull(dataLiquidacao);

        if (lancamento.getStatus() != StatusLancamento.PENDENTE) {
            throw new IllegalStateException(
                    "Somente lançamentos pendentes podem ser liquidados.");
        }

        if (!conta.isAtivo()) {
            throw new IllegalArgumentException(
                    "A conta financeira está inativa.");
        }

        if (conta.getContexto() != lancamento.getContexto()) {
            throw new IllegalArgumentException(
                    "A conta não corresponde ao contexto do lançamento.");
        }

        ContaFinanceira contaPrevista = lancamento.getConta();
        if (contaPrevista != null && contaPrevista != conta
                && (contaPrevista.getId() == null || !contaPrevista.getId().equals(conta.getId()))) {
            throw new IllegalArgumentException("A liquidação deve utilizar a conta do lançamento.");
        }

        if (observacao != null && observacao.length() > 1000) {
            throw new IllegalArgumentException(
                    "A observação deve possuir até 1000 caracteres.");
        }

        this.lancamento = lancamento;
        this.conta = conta;
        this.valor = ValorMonetario.positivo(valor);
        this.dataLiquidacao = dataLiquidacao;
        this.observacao = observacao;

        lancamento.liquidar();
    }

}
