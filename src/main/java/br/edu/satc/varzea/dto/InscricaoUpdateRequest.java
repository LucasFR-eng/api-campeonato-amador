package br.edu.satc.varzea.dto;

import br.edu.satc.varzea.entity.StatusInscricao;
import jakarta.validation.constraints.NotNull;

/**
 * Dados de atualização de uma inscrição existente.
 * Permite alterar o {@code status} e, opcionalmente, substituir o {@code timeId}.
 */
public record InscricaoUpdateRequest(
        @NotNull StatusInscricao status,
        Long timeId
) {
}