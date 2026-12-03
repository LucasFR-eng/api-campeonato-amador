package br.edu.satc.varzea.dto;

import jakarta.validation.constraints.NotNull;

/** Pedido de inscrição de um time; o campeonato vem na rota {@code POST /campeonatos/{id}/inscricoes}. */
public record InscricaoRequest(
        @NotNull Long timeId
) {
}
