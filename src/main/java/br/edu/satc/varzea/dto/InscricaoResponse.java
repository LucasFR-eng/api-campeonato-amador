package br.edu.satc.varzea.dto;

import br.edu.satc.varzea.entity.Inscricao;
import br.edu.satc.varzea.entity.StatusInscricao;

import java.time.LocalDateTime;

public record InscricaoResponse(
        Long id,
        Long campeonatoId,
        String campeonatoNome,
        Long timeId,
        String timeNome,
        LocalDateTime dataInscricao,
        StatusInscricao status
) {

    public static InscricaoResponse de(Inscricao inscricao) {
        return new InscricaoResponse(
                inscricao.getId(),
                inscricao.getCampeonato().getId(),
                inscricao.getCampeonato().getNome(),
                inscricao.getTime().getId(),
                inscricao.getTime().getNome(),
                inscricao.getDataInscricao(),
                inscricao.getStatus()
        );
    }
}