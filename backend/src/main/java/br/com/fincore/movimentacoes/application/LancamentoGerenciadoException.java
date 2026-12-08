package br.com.fincore.movimentacoes.application;

public class LancamentoGerenciadoException extends RuntimeException {
    public LancamentoGerenciadoException() {
        super("A despesa está vinculada a uma fatura ou parcela e só admite liquidação.");
    }
}
