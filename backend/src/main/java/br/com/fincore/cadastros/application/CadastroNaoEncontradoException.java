
package br.com.fincore.cadastros.application;

public class CadastroNaoEncontradoException
        extends RuntimeException {

    public CadastroNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
