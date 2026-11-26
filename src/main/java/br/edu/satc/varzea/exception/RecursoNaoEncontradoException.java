package br.edu.satc.varzea.exception;

/**
 * Recurso pedido não existe. Vira {@code 404 Not Found}.
 * Ex.: {@code throw new RecursoNaoEncontradoException("Time", id);}
 */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }

    public RecursoNaoEncontradoException(String recurso, Object id) {
        super(recurso + " com id " + id + " não encontrado(a).");
    }
}
