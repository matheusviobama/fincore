package br.com.fincore.movimentacoes.presentation.dto;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.application.TransferenciaService;

import java.time.LocalDate;

public record TransferenciaResponse(Long id, Conta origem, Conta destino, String descricao,
                                    String valor, LocalDate dataTransferencia) {
    public record Conta(Long id, String nome, ContextoFinanceiro contexto) {
        private Conta(TransferenciaService.Conta conta) {
            this(conta.id(), conta.nome(), conta.contexto());
        }
    }

    public static TransferenciaResponse de(TransferenciaService.Registro registro) {
        return new TransferenciaResponse(registro.id(), new Conta(registro.origem()), new Conta(registro.destino()),
                registro.descricao(), registro.valor().toPlainString(), registro.data());
    }
}
