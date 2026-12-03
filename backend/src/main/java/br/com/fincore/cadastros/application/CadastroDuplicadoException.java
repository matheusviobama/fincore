
package br.com.fincore.cadastros.application;

public class CadastroDuplicadoException
        extends RuntimeException {

    public CadastroDuplicadoException(String mensagem) {
        super(mensagem);
    }
}
