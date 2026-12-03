package br.edu.satc.varzea.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Placar final de uma partida. Gols não podem ser negativos (regra 5 do README). */
public record PlacarRequest(
        @NotNull @Min(0) Integer golsMandante,
        @NotNull @Min(0) Integer golsVisitante
) {
}
