package br.com.fincore.movimentacoes.domain;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "financiamento")
public class Financiamento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String descricao;

    @Column(name = "chave_operacao", nullable = false, updatable = false)
    private UUID chaveOperacao;

    protected Financiamento() {}

    public Financiamento(String descricao, UUID chaveOperacao) {
        if (descricao == null || descricao.isBlank() || descricao.strip().length() > 160) {
            throw new IllegalArgumentException("Informe uma descrição de até 160 caracteres.");
        }
        this.descricao = descricao.strip();
        this.chaveOperacao = Objects.requireNonNull(chaveOperacao);
    }

    public static List<LocalDate> validarVencimentos(int quantidade, LocalDate proximo, List<LocalDate> demais) {
        var vencimentos = new ArrayList<LocalDate>();
        vencimentos.add(Objects.requireNonNull(proximo));
        vencimentos.addAll(demais);
        if (quantidade != vencimentos.size()) {
            throw new IllegalArgumentException("Informe um vencimento para cada parcela restante.");
        }
        for (int indice = 1; indice < vencimentos.size(); indice++) {
            if (!vencimentos.get(indice).isAfter(vencimentos.get(indice - 1))) {
                throw new IllegalArgumentException("Os vencimentos devem estar em ordem crescente e ser distintos.");
            }
        }
        return List.copyOf(vencimentos);
    }

    public Long getId() { return id; }

    public String getDescricao() { return descricao; }
}
