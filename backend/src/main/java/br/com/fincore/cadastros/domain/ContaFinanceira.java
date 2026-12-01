
package br.com.fincore.cadastros.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "conta_financeira")
public class ContaFinanceira {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private ContextoFinanceiro contexto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoConta tipo;

    @Column(name = "saldo_inicial", nullable = false,
            precision = 19, scale = 2)
    private BigDecimal saldoInicial = BigDecimal.ZERO;

    @Column(name = "data_saldo_inicial", nullable = false)
    private LocalDate dataSaldoInicial;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em")
    private LocalDateTime atualizadoEm;

    protected ContaFinanceira() {
    }

    public ContaFinanceira(
            String nome,
            ContextoFinanceiro contexto,
            TipoConta tipo,
            BigDecimal saldoInicial,
            LocalDate dataSaldoInicial) {

        this.nome = validarNome(nome);
        this.contexto = Objects.requireNonNull(contexto);
        this.tipo = Objects.requireNonNull(tipo);
        this.saldoInicial = validarSaldo(saldoInicial);
        this.dataSaldoInicial =
                Objects.requireNonNull(dataSaldoInicial);
        this.ativo = true;
    }

    public void atualizar(String nome, TipoConta tipo) {
        String nomeValidado = validarNome(nome);
        Objects.requireNonNull(tipo);

        this.nome = nomeValidado;
        this.tipo = tipo;
    }

    public void inativar() {
        this.ativo = false;
    }

    public void ativar() {
        this.ativo = true;
    }

    private static String validarNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome da conta é obrigatório.");
        }

        String nomeNormalizado = nome.strip();

        if (nomeNormalizado.length() > 100) {
            throw new IllegalArgumentException(
                    "O nome deve possuir até 100 caracteres.");
        }

        return nomeNormalizado;
    }

    private static BigDecimal validarSaldo(BigDecimal valor) {
        if (valor == null) {
            throw new IllegalArgumentException(
                    "O saldo inicial é obrigatório.");
        }

        BigDecimal saldo;

        try {
            saldo = valor.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "O saldo deve possuir até duas casas decimais.", e);
        }

        if (saldo.precision() > 19) {
            throw new IllegalArgumentException(
                    "O saldo excede o limite monetário permitido.");
        }

        return saldo;
    }

    @PrePersist
    private void prePersist() {
        criadoEm = LocalDateTime.now();
    }

    @PreUpdate
    private void preUpdate() {
        atualizadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public ContextoFinanceiro getContexto() {
        return contexto;
    }

    public TipoConta getTipo() {
        return tipo;
    }

    public BigDecimal getSaldoInicial() {
        return saldoInicial;
    }

    public LocalDate getDataSaldoInicial() {
        return dataSaldoInicial;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
