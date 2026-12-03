package br.edu.satc.varzea.dto;

import br.edu.satc.varzea.entity.Modalidade;
import br.edu.satc.varzea.entity.StatusCampeonato;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Dados de entrada do campeonato.
 * {@code status} é opcional: na criação vira INSCRICOES_ABERTAS e na atualização mantém o atual.
 */
public record CampeonatoRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotNull Modalidade modalidade,
        @NotNull @Min(2000) @Max(2100) Integer temporada,
        @NotNull LocalDate dataInicio,
        LocalDate dataFim,
        @NotNull @Min(2) Integer maxTimes,
        StatusCampeonato status
) {
}
