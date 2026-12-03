package br.edu.satc.varzea.dto;

import br.edu.satc.varzea.entity.StatusInscricao;
import jakarta.validation.constraints.NotNull;

/**
 * Dados de entrada para inscrever um time no campeonato.
 * {@code status} é opcional: se omitido na criação, assume CONFIRMADA.
 */
public record InscricaoRequest(
        @NotNull Long timeId,
        StatusInscricao status
) {
}