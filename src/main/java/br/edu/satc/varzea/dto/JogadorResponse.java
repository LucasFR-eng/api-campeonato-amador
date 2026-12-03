package br.edu.satc.varzea.dto;

import br.edu.satc.varzea.entity.Jogador;
import br.edu.satc.varzea.entity.Posicao;

import java.time.LocalDate;

public record JogadorResponse(
        Long id,
        String nome,
        String cpf,
        LocalDate dataNascimento,
        Posicao posicao,
        Integer numeroCamisa,
        Long timeId,
        String timeNome
) {

    public static JogadorResponse de(Jogador jogador) {
        return new JogadorResponse(jogador.getId(), jogador.getNome(), jogador.getCpf(),
                jogador.getDataNascimento(), jogador.getPosicao(), jogador.getNumeroCamisa(),
                jogador.getTime().getId(), jogador.getTime().getNome());
    }
}
