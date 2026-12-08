
package br.com.fincore.movimentacoes.domain;

import br.com.fincore.cadastros.domain.Categoria;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.cadastros.domain.ContaFinanceira;
import br.com.fincore.shared.domain.ValorMonetario;
import java.util.Objects;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "lancamento_financeiro")
public class LancamentoFinanceiro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conta_id")
    private ContaFinanceira conta;

    @Column(nullable = false, length = 200)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private ContextoFinanceiro contexto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoLancamento tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private StatusLancamento status =
            StatusLancamento.PENDENTE;

    @Column(name = "valor_previsto", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal valorPrevisto;

    @Column(name = "data_competencia", nullable = false)
    private LocalDate dataCompetencia;

    @Column(name = "data_vencimento")
    private LocalDate dataVencimento;

    @Column(length = 1000)
    private String observacao;

    @Column(name = "obrigacao_gerenciada", nullable = false, updatable = false)
    private boolean obrigacaoGerenciada;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em")
    private LocalDateTime atualizadoEm;

    protected LancamentoFinanceiro() {
    }

    @PrePersist
    private void prePersist() {
        criadoEm = LocalDateTime.now();
    }

    @PreUpdate
    private void preUpdate() {
        atualizadoEm = LocalDateTime.now();
    }

    public LancamentoFinanceiro(
            Categoria categoria,
            String descricao,
            ContextoFinanceiro contexto,
            TipoLancamento tipo,
            BigDecimal valorPrevisto,
            LocalDate dataCompetencia,
            LocalDate dataVencimento,
            String observacao) {

        this.tipo = Objects.requireNonNull(tipo);
        this.dataCompetencia = Objects.requireNonNull(dataCompetencia);
        definirDados(categoria, descricao, contexto, valorPrevisto, dataVencimento);
        if (observacao != null && observacao.length() > 1000) {
            throw new IllegalArgumentException(
                    "A observação deve possuir até 1000 caracteres.");
        }

        this.observacao = observacao;
        this.status = StatusLancamento.PENDENTE;
    }

    public LancamentoFinanceiro(Categoria categoria, ContaFinanceira conta, String descricao,
                                ContextoFinanceiro contexto, TipoLancamento tipo,
                                BigDecimal valorPrevisto, LocalDate dataCompetencia, LocalDate dataVencimento) {
        this(categoria, descricao, contexto, tipo, valorPrevisto, dataCompetencia, dataVencimento, null);
        validarConta(conta, contexto);
        this.conta = conta;
    }

    public void atualizar(Categoria categoria, ContaFinanceira conta, String descricao,
                          ContextoFinanceiro contexto, BigDecimal valorPrevisto,
                          LocalDate dataCompetencia, LocalDate dataVencimento) {
        validarPendente();
        validarConta(conta, contexto);
        Objects.requireNonNull(dataCompetencia);
        definirDados(categoria, descricao, contexto, valorPrevisto, dataVencimento);
        this.conta = conta;
        this.dataCompetencia = dataCompetencia;
    }

    public static LancamentoFinanceiro despesaGerenciada(Categoria categoria, ContaFinanceira conta, String descricao,
                                                         ContextoFinanceiro contexto, BigDecimal valorPrevisto,
                                                         LocalDate dataCompetencia, LocalDate dataVencimento) {
        var despesa = new LancamentoFinanceiro(categoria, conta, descricao, contexto, TipoLancamento.DESPESA,
                valorPrevisto, dataCompetencia, Objects.requireNonNull(dataVencimento));
        despesa.obrigacaoGerenciada = true;
        return despesa;
    }

    public boolean isObrigacaoGerenciada() {
        return obrigacaoGerenciada;
    }

    public ContaFinanceira getConta() {
        return conta;
    }

    private void definirDados(Categoria categoria, String descricao, ContextoFinanceiro contexto,
                              BigDecimal valorPrevisto, LocalDate dataVencimento) {
        Objects.requireNonNull(categoria);

        if (!categoria.isAtivo()) {
            throw new IllegalArgumentException(
                    "A categoria está inativa.");
        }

        if (!categoria.getTipo().name().equals(tipo.name())) {
            throw new IllegalArgumentException(
                    "A categoria não corresponde ao tipo do lançamento.");
        }

        if (descricao == null || descricao.isBlank()
                || descricao.strip().length() > 200) {
            throw new IllegalArgumentException(
                    "Informe uma descrição válida de até 200 caracteres.");
        }

        Objects.requireNonNull(contexto);
        this.valorPrevisto = ValorMonetario.positivo(valorPrevisto);
        this.categoria = categoria;
        this.contexto = contexto;
        this.descricao = descricao.strip();
        this.dataVencimento = dataVencimento;
    }

    private void validarConta(ContaFinanceira conta, ContextoFinanceiro contexto) {
        Objects.requireNonNull(conta);
        if (!conta.isAtivo()) {
            throw new IllegalArgumentException("A conta financeira está inativa.");
        }
        if (conta.getContexto() != contexto) {
            throw new IllegalArgumentException("A conta não corresponde ao contexto do lançamento.");
        }
    }

    void liquidar() {

        validarPendente();

        this.status = StatusLancamento.LIQUIDADO;
    }

    public void cancelar() {

        validarPendente();

        this.status = StatusLancamento.CANCELADO;
    }

    public boolean isVencido(LocalDate dataReferencia) {

        Objects.requireNonNull(dataReferencia);

        return status == StatusLancamento.PENDENTE
                && dataVencimento != null
                && dataVencimento.isBefore(dataReferencia);
    }

    public Long getId() {
        return id;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public String getDescricao() {
        return descricao;
    }

    public ContextoFinanceiro getContexto() {
        return contexto;
    }

    public TipoLancamento getTipo() {
        return tipo;
    }

    public StatusLancamento getStatus() {
        return status;
    }

    public BigDecimal getValorPrevisto() {
        return valorPrevisto;
    }

    public LocalDate getDataCompetencia() {
        return dataCompetencia;
    }

    public LocalDate getDataVencimento() {
        return dataVencimento;
    }

    public String getObservacao() {
        return observacao;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    private void validarPendente() {

        if (status != StatusLancamento.PENDENTE) {
            throw new IllegalStateException(
                    "O lançamento não está pendente.");
        }
    }

}
