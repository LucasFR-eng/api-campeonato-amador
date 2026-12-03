package br.edu.satc.varzea.service;

import br.edu.satc.varzea.dto.JogadorRequest;
import br.edu.satc.varzea.dto.JogadorResponse;
import br.edu.satc.varzea.entity.Jogador;
import br.edu.satc.varzea.entity.Posicao;
import br.edu.satc.varzea.entity.Time;
import br.edu.satc.varzea.exception.ConflitoException;
import br.edu.satc.varzea.exception.RecursoNaoEncontradoException;
import br.edu.satc.varzea.repository.JogadorRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static br.edu.satc.varzea.repository.JogadorRepository.doTime;
import static br.edu.satc.varzea.repository.JogadorRepository.naPosicao;
import static br.edu.satc.varzea.repository.JogadorRepository.nomeContem;

@Service
public class JogadorService {

    private final JogadorRepository jogadorRepository;
    private final TimeService timeService;

    public JogadorService(JogadorRepository jogadorRepository, TimeService timeService) {
        this.jogadorRepository = jogadorRepository;
        this.timeService = timeService;
    }

    @Transactional(readOnly = true)
    public Page<JogadorResponse> listar(Long timeId, Posicao posicao, String nome, Pageable pageable) {
        return jogadorRepository.findAll(doTime(timeId).and(naPosicao(posicao)).and(nomeContem(nome)), pageable)
                .map(JogadorResponse::de);
    }

    @Transactional(readOnly = true)
    public JogadorResponse buscar(Long id) {
        return JogadorResponse.de(buscarEntidade(id));
    }

    @Transactional
    public JogadorResponse criar(JogadorRequest request) {
        if (jogadorRepository.existsByCpf(request.cpf())) {
            throw new ConflitoException("Já existe um jogador com o CPF informado.");
        }
        Time time = timeService.buscarEntidade(request.timeId());
        if (request.numeroCamisa() != null
                && jogadorRepository.existsByTimeIdAndNumeroCamisa(time.getId(), request.numeroCamisa())) {
            throw camisaEmUso(request.numeroCamisa(), time);
        }
        Jogador jogador = new Jogador(request.nome().trim(), request.cpf(), request.dataNascimento(),
                request.posicao(), request.numeroCamisa(), time);
        return JogadorResponse.de(jogadorRepository.save(jogador));
    }

    /** Trocar o timeId transfere o jogador: ele continua em um único time por vez. */
    @Transactional
    public JogadorResponse atualizar(Long id, JogadorRequest request) {
        Jogador jogador = buscarEntidade(id);
        if (jogadorRepository.existsByCpfAndIdNot(request.cpf(), id)) {
            throw new ConflitoException("Já existe um jogador com o CPF informado.");
        }
        Time time = timeService.buscarEntidade(request.timeId());
        if (request.numeroCamisa() != null
                && jogadorRepository.existsByTimeIdAndNumeroCamisaAndIdNot(time.getId(), request.numeroCamisa(), id)) {
            throw camisaEmUso(request.numeroCamisa(), time);
        }
        jogador.setNome(request.nome().trim());
        jogador.setCpf(request.cpf());
        jogador.setDataNascimento(request.dataNascimento());
        jogador.setPosicao(request.posicao());
        jogador.setNumeroCamisa(request.numeroCamisa());
        jogador.setTime(time);
        return JogadorResponse.de(jogador);
    }

    @Transactional
    public void excluir(Long id) {
        jogadorRepository.delete(buscarEntidade(id));
    }

    private Jogador buscarEntidade(Long id) {
        return jogadorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Jogador", id));
    }

    private ConflitoException camisaEmUso(Integer numero, Time time) {
        return new ConflitoException("A camisa " + numero + " já está em uso no time '" + time.getNome() + "'.");
    }
}
