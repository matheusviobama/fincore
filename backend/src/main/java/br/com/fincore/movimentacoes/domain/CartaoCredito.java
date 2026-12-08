package br.com.fincore.movimentacoes.domain;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import jakarta.persistence.*;

import java.util.Objects;

@Entity
@Table(name = "cartao_credito")
public class CartaoCredito {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String identificacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private ContextoFinanceiro contexto;

    @Column(nullable = false)
    private boolean ativo = true;

    protected CartaoCredito() {}

    public CartaoCredito(String identificacao, ContextoFinanceiro contexto) {
        if (identificacao == null || identificacao.isBlank() || identificacao.strip().length() > 100) {
            throw new IllegalArgumentException("Informe uma identificação de até 100 caracteres.");
        }
        this.identificacao = identificacao.strip();
        this.contexto = Objects.requireNonNull(contexto);
    }

    public Long getId() { return id; }

    public String getIdentificacao() { return identificacao; }

    public ContextoFinanceiro getContexto() { return contexto; }

    public boolean isAtivo() { return ativo; }

    public void alterarStatus(boolean ativo) {
        this.ativo = ativo;
    }
}
