package br.edu.satc.varzea.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TimeRequest(
        @NotBlank @Size(max = 100) String nome,
        @NotBlank @Size(max = 100) String cidade,
        @NotBlank @Size(max = 100) String responsavel,
        @Size(max = 20) String telefoneContato,
        @PastOrPresent LocalDate dataFundacao
) {
}
