package br.edu.satc.varzea.dto;

import br.edu.satc.varzea.entity.Time;

import java.time.LocalDate;

public record TimeResponse(
        Long id,
        String nome,
        String cidade,
        String responsavel,
        String telefoneContato,
        LocalDate dataFundacao
) {

    public static TimeResponse de(Time time) {
        return new TimeResponse(time.getId(), time.getNome(), time.getCidade(), time.getResponsavel(),
                time.getTelefoneContato(), time.getDataFundacao());
    }
}
