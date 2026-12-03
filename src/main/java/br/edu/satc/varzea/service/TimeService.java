package br.edu.satc.varzea.service;

import br.edu.satc.varzea.dto.TimeRequest;
import br.edu.satc.varzea.dto.TimeResponse;
import br.edu.satc.varzea.entity.Time;
import br.edu.satc.varzea.exception.ConflitoException;
import br.edu.satc.varzea.exception.RecursoNaoEncontradoException;
import br.edu.satc.varzea.repository.TimeRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static br.edu.satc.varzea.repository.TimeRepository.cidadeContem;
import static br.edu.satc.varzea.repository.TimeRepository.nomeContem;

@Service
public class TimeService {

    private final TimeRepository timeRepository;

    public TimeService(TimeRepository timeRepository) {
        this.timeRepository = timeRepository;
    }

    @Transactional(readOnly = true)
    public Page<TimeResponse> listar(String nome, String cidade, Pageable pageable) {
        return timeRepository.findAll(nomeContem(nome).and(cidadeContem(cidade)), pageable)
                .map(TimeResponse::de);
    }

    @Transactional(readOnly = true)
    public TimeResponse buscar(Long id) {
        return TimeResponse.de(buscarEntidade(id));
    }

    @Transactional
    public TimeResponse criar(TimeRequest request) {
        String nome = request.nome().trim();
        if (timeRepository.existsByNomeIgnoreCase(nome)) {
            throw new ConflitoException("Já existe um time com o nome '" + nome + "'.");
        }
        Time time = new Time(nome, request.cidade().trim(), request.responsavel().trim(),
                request.telefoneContato(), request.dataFundacao());
        return TimeResponse.de(timeRepository.save(time));
    }

    @Transactional
    public TimeResponse atualizar(Long id, TimeRequest request) {
        Time time = buscarEntidade(id);
        String nome = request.nome().trim();
        if (timeRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new ConflitoException("Já existe um time com o nome '" + nome + "'.");
        }
        time.setNome(nome);
        time.setCidade(request.cidade().trim());
        time.setResponsavel(request.responsavel().trim());
        time.setTelefoneContato(request.telefoneContato());
        time.setDataFundacao(request.dataFundacao());
        return TimeResponse.de(time);
    }

    @Transactional
    public void excluir(Long id) {
        Time time = buscarEntidade(id);
        timeRepository.delete(time);
    }

    /** Usado também por outros services (Jogador, Inscrição, Partida) para carregar o time. */
    @Transactional(readOnly = true)
    public Time buscarEntidade(Long id) {
        return timeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Time", id));
    }
}
