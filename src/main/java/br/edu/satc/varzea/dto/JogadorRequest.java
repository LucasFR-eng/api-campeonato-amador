package br.edu.satc.varzea.dto;

import br.edu.satc.varzea.entity.Posicao;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record JogadorRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Pattern(regexp = "\\d{11}", message = "deve ter 11 dígitos, só números") String cpf,
        @NotNull @Past LocalDate dataNascimento,
        @NotNull Posicao posicao,
        @Min(1) @Max(99) Integer numeroCamisa,
        @NotNull Long timeId
) {
}
