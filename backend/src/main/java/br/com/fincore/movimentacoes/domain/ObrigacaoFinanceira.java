package br.com.fincore.movimentacoes.domain;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;

@Entity
@Table(name = "obrigacao_financeira")
public class ObrigacaoFinanceira {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lancamento_id", nullable = false, unique = true)
    private LancamentoFinanceiro lancamento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cartao_id")
    private CartaoCredito cartao;

    @Column(name = "mes_referencia")
    private LocalDate mesReferencia;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "financiamento_id")
    private Financiamento financiamento;

    @Column(name = "numero_parcela")
    private Integer numeroParcela;

    protected ObrigacaoFinanceira() {}

    private ObrigacaoFinanceira(LancamentoFinanceiro lancamento) {
        this.lancamento = Objects.requireNonNull(lancamento);
        if (!lancamento.isObrigacaoGerenciada()) {
            throw new IllegalArgumentException("A obrigação requer uma despesa gerenciada.");
        }
    }

    public static ObrigacaoFinanceira fatura(CartaoCredito cartao, YearMonth referencia, LancamentoFinanceiro despesa) {
        var fatura = new ObrigacaoFinanceira(despesa);
        fatura.cartao = Objects.requireNonNull(cartao);
        fatura.mesReferencia = referencia.atDay(1);
        return fatura;
    }

    public static ObrigacaoFinanceira parcela(Financiamento financiamento, int numero, LancamentoFinanceiro despesa) {
        if (numero <= 0) throw new IllegalArgumentException("Número de parcela inválido.");
        var parcela = new ObrigacaoFinanceira(despesa);
        parcela.financiamento = Objects.requireNonNull(financiamento);
        parcela.numeroParcela = numero;
        return parcela;
    }

    public Long getId() { return id; }

    public LancamentoFinanceiro getLancamento() { return lancamento; }

    public CartaoCredito getCartao() { return cartao; }

    public LocalDate getMesReferencia() { return mesReferencia; }

    public Financiamento getFinanciamento() { return financiamento; }

    public Integer getNumeroParcela() { return numeroParcela; }
}
