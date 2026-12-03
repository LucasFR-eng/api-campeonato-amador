package br.edu.satc.varzea.exception;

/**
 * Requisição malformada que não passa pelo Bean Validation (ex.: cabeçalho inválido).
 * Vira {@code 400 Bad Request}.
 */
public class RequisicaoInvalidaException extends RuntimeException {

    public RequisicaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
