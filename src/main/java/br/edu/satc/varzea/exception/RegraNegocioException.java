package br.edu.satc.varzea.exception;

/**
 * Requisição válida no formato, mas que quebra uma regra do campeonato.
 * Vira {@code 422 Unprocessable Entity}.
 * Ex.: inscrição em campeonato que não está com INSCRICOES_ABERTAS, mandante igual ao visitante.
 */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
