package br.edu.satc.varzea.dto;

import br.edu.satc.varzea.entity.StatusInscricao;
import jakarta.validation.constraints.NotNull;

/** Atualização da inscrição: confirmar ou cancelar. */
public record InscricaoStatusRequest(
        @NotNull StatusInscricao status
) {
}
