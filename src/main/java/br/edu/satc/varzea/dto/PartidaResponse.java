package br.edu.satc.varzea.dto;

import br.edu.satc.varzea.entity.Partida;
import br.edu.satc.varzea.entity.StatusPartida;

import java.time.LocalDateTime;

public record PartidaResponse(
        Long id,
        Long campeonatoId,
        String campeonatoNome,
        Integer rodada,
        LocalDateTime dataHora,
        String local,
        Long mandanteId,
        String mandanteNome,
        Long visitanteId,
        String visitanteNome,
        Integer golsMandante,
        Integer golsVisitante,
        StatusPartida status
) {

    public static PartidaResponse de(Partida partida) {
        return new PartidaResponse(partida.getId(),
                partida.getCampeonato().getId(), partida.getCampeonato().getNome(),
                partida.getRodada(), partida.getDataHora(), partida.getLocal(),
                partida.getMandante().getId(), partida.getMandante().getNome(),
                partida.getVisitante().getId(), partida.getVisitante().getNome(),
                partida.getGolsMandante(), partida.getGolsVisitante(), partida.getStatus());
    }
}
