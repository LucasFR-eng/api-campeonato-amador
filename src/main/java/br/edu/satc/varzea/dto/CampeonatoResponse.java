package br.edu.satc.varzea.dto;

import br.edu.satc.varzea.entity.Campeonato;
import br.edu.satc.varzea.entity.Modalidade;
import br.edu.satc.varzea.entity.StatusCampeonato;

import java.time.LocalDate;

public record CampeonatoResponse(
        Long id,
        String nome,
        Modalidade modalidade,
        Integer temporada,
        LocalDate dataInicio,
        LocalDate dataFim,
        Integer maxTimes,
        StatusCampeonato status
) {

    public static CampeonatoResponse de(Campeonato campeonato) {
        return new CampeonatoResponse(campeonato.getId(), campeonato.getNome(), campeonato.getModalidade(),
                campeonato.getTemporada(), campeonato.getDataInicio(), campeonato.getDataFim(),
                campeonato.getMaxTimes(), campeonato.getStatus());
    }
}
