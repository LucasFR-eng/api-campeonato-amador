package br.edu.satc.varzea.exception;

/**
 * Conflito com o estado atual dos dados. Vira {@code 409 Conflict}.
 * Ex.: nome de time ou CPF duplicado, excluir time que já tem partidas.
 */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
