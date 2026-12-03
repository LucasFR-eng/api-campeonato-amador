package br.edu.satc.varzea.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Dados de entrada para agendar ou remarcar uma partida.
 * O status não vem aqui: toda partida nasce AGENDADA, e o placar é lançado em
 * {@code PATCH /partidas/{id}/placar} ({@link PlacarRequest}).
 */
public record PartidaRequest(
        @NotNull Long campeonatoId,
        @NotNull Long mandanteId,
        @NotNull Long visitanteId,
        @NotNull @Min(1) Integer rodada,
        @NotNull LocalDateTime dataHora,
        @Size(max = 120) String local
) {
}
