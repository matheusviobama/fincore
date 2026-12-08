package br.com.fincore.movimentacoes.application;

public class LancamentoNaoPendenteException extends RuntimeException {
    public LancamentoNaoPendenteException() {
        super("Somente lançamentos pendentes podem ser alterados, cancelados ou liquidados.");
    }
}
