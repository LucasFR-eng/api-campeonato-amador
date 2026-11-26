package br.edu.satc.varzea.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Corpo padrão de toda resposta de erro da API.
 * {@code campos} só aparece em erro de validação (400).
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiErro(
        OffsetDateTime timestamp,
        int status,
        String erro,
        String mensagem,
        String caminho,
        List<CampoInvalido> campos
) {

    public record CampoInvalido(String campo, String mensagem) {
    }
}
