package br.edu.satc.varzea.service;

import br.edu.satc.varzea.dto.InscricaoRequest;
import br.edu.satc.varzea.dto.InscricaoResponse;
import br.edu.satc.varzea.dto.InscricaoUpdateRequest;
import br.edu.satc.varzea.entity.Campeonato;
import br.edu.satc.varzea.entity.Inscricao;
import br.edu.satc.varzea.entity.StatusCampeonato;
import br.edu.satc.varzea.entity.StatusInscricao;
import br.edu.satc.varzea.entity.Time;
import br.edu.satc.varzea.exception.ConflitoException;
import br.edu.satc.varzea.exception.RecursoNaoEncontradoException;
import br.edu.satc.varzea.exception.RegraNegocioException;
import br.edu.satc.varzea.repository.InscricaoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static br.edu.satc.varzea.repository.InscricaoRepository.comStatus;
import static br.edu.satc.varzea.repository.InscricaoRepository.doCampeonato;

@Service
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final CampeonatoService campeonatoService;
    private final TimeService timeService;

    public InscricaoService(InscricaoRepository inscricaoRepository,
                            CampeonatoService campeonatoService,
                            TimeService timeService) {
        this.inscricaoRepository = inscricaoRepository;
        this.campeonatoService = campeonatoService;
        this.timeService = timeService;
    }

    @Transactional(readOnly = true)
    public Page<InscricaoResponse> listarPorCampeonato(Long campeonatoId, StatusInscricao status, Pageable pageable) {
        campeonatoService.buscarEntidade(campeonatoId);
        return inscricaoRepository.findAll(doCampeonato(campeonatoId).and(comStatus(status)), pageable)
                .map(InscricaoResponse::de);
    }

    @Transactional(readOnly = true)
    public InscricaoResponse buscar(Long id) {
        return InscricaoResponse.de(buscarEntidade(id));
    }

    @Transactional
    public InscricaoResponse criar(Long campeonatoId, InscricaoRequest request) {
        Campeonato campeonato = campeonatoService.buscarEntidade(campeonatoId);
        Time time = timeService.buscarEntidade(request.timeId());

        validarInscricoesAbertas(campeonato);

        if (request.status() == StatusInscricao.CANCELADA) {
            throw new RegraNegocioException("Não é possível criar uma inscrição já com status CANCELADA.");
        }
        if (inscricaoRepository.existsByCampeonatoIdAndTimeId(campeonatoId, request.timeId())) {
            throw new ConflitoException("O time '" + time.getNome() + "' já está inscrito neste campeonato.");
        }
        validarVagasDisponiveis(campeonato);

        StatusInscricao statusInicial = request.status() != null ? request.status() : StatusInscricao.CONFIRMADA;
        Inscricao inscricao = new Inscricao(campeonato, time, LocalDateTime.now(), statusInicial);
        return InscricaoResponse.de(inscricaoRepository.save(inscricao));
    }

    @Transactional
    public InscricaoResponse atualizar(Long id, InscricaoUpdateRequest request) {
        Inscricao inscricao = buscarEntidade(id);
        Campeonato campeonato = inscricao.getCampeonato();

        if (request.timeId() != null && !request.timeId().equals(inscricao.getTime().getId())) {
            validarInscricoesAbertas(campeonato);
            Time novoTime = timeService.buscarEntidade(request.timeId());
            if (inscricaoRepository.existsByCampeonatoIdAndTimeIdAndIdNot(campeonato.getId(), request.timeId(), id)) {
                throw new ConflitoException("O time '" + novoTime.getNome() + "' já está inscrito neste campeonato.");
            }
            inscricao.setTime(novoTime);
        }

        if (inscricao.getStatus() == StatusInscricao.CANCELADA && request.status() != StatusInscricao.CANCELADA) {
            validarInscricoesAbertas(campeonato);
            validarVagasDisponiveis(campeonato);
        }

        inscricao.setStatus(request.status());
        return InscricaoResponse.de(inscricao);
    }

    @Transactional
    public void excluir(Long id) {
        inscricaoRepository.delete(buscarEntidade(id));
    }

    @Transactional(readOnly = true)
    public Inscricao buscarEntidade(Long id) {
        return inscricaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição", id));
    }

    private void validarInscricoesAbertas(Campeonato campeonato) {
        if (campeonato.getStatus() != StatusCampeonato.INSCRICOES_ABERTAS) {
            throw new RegraNegocioException("O campeonato '" + campeonato.getNome()
                    + "' não está com inscrições abertas (status atual: " + campeonato.getStatus() + ").");
        }
    }

    private void validarVagasDisponiveis(Campeonato campeonato) {
        long inscritosAtivos = inscricaoRepository.countByCampeonatoIdAndStatusNot(
                campeonato.getId(), StatusInscricao.CANCELADA);
        if (inscritosAtivos >= campeonato.getMaxTimes()) {
            throw new RegraNegocioException("O campeonato '" + campeonato.getNome()
                    + "' já atingiu o limite máximo de " + campeonato.getMaxTimes() + " times inscritos.");
        }
    }
}