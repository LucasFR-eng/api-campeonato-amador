package br.edu.satc.varzea.service;

import br.edu.satc.varzea.dto.PartidaRequest;
import br.edu.satc.varzea.dto.PartidaResponse;
import br.edu.satc.varzea.dto.PlacarRequest;
import br.edu.satc.varzea.entity.Campeonato;
import br.edu.satc.varzea.entity.Partida;
import br.edu.satc.varzea.entity.StatusInscricao;
import br.edu.satc.varzea.entity.StatusPartida;
import br.edu.satc.varzea.entity.Time;
import br.edu.satc.varzea.exception.ConflitoException;
import br.edu.satc.varzea.exception.RecursoNaoEncontradoException;
import br.edu.satc.varzea.exception.RegraNegocioException;
import br.edu.satc.varzea.repository.InscricaoRepository;
import br.edu.satc.varzea.repository.PartidaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static br.edu.satc.varzea.repository.PartidaRepository.comStatus;
import static br.edu.satc.varzea.repository.PartidaRepository.doCampeonato;
import static br.edu.satc.varzea.repository.PartidaRepository.naRodada;

@Service
public class PartidaService {

    private final PartidaRepository partidaRepository;
    private final CampeonatoService campeonatoService;
    private final TimeService timeService;
    private final InscricaoRepository inscricaoRepository;

    public PartidaService(PartidaRepository partidaRepository, CampeonatoService campeonatoService,
                          TimeService timeService, InscricaoRepository inscricaoRepository) {
        this.partidaRepository = partidaRepository;
        this.campeonatoService = campeonatoService;
        this.timeService = timeService;
        this.inscricaoRepository = inscricaoRepository;
    }

    @Transactional(readOnly = true)
    public Page<PartidaResponse> listar(Long campeonatoId, Integer rodada, StatusPartida status, Pageable pageable) {
        return partidaRepository.findAll(doCampeonato(campeonatoId).and(naRodada(rodada)).and(comStatus(status)),
                        pageable)
                .map(PartidaResponse::de);
    }

    @Transactional(readOnly = true)
    public PartidaResponse buscar(Long id) {
        return PartidaResponse.de(buscarEntidade(id));
    }

    /** Toda partida nasce AGENDADA e sem placar. */
    @Transactional
    public PartidaResponse criar(PartidaRequest request) {
        validarTimesDiferentes(request);
        Campeonato campeonato = campeonatoService.buscarEntidade(request.campeonatoId());
        Time mandante = timeService.buscarEntidade(request.mandanteId());
        Time visitante = timeService.buscarEntidade(request.visitanteId());
        exigirInscritos(campeonato, mandante, visitante);
        Partida partida = new Partida(campeonato, mandante, visitante, request.rodada(),
                request.dataHora(), limpar(request.local()));
        return PartidaResponse.de(partidaRepository.save(partida));
    }

    /** Remarca a partida (times, rodada, data, local). Só vale para partida AGENDADA. */
    @Transactional
    public PartidaResponse atualizar(Long id, PartidaRequest request) {
        Partida partida = buscarEntidade(id);
        exigirAgendada(partida, "alterar");
        validarTimesDiferentes(request);
        Campeonato campeonato = campeonatoService.buscarEntidade(request.campeonatoId());
        Time mandante = timeService.buscarEntidade(request.mandanteId());
        Time visitante = timeService.buscarEntidade(request.visitanteId());
        exigirInscritos(campeonato, mandante, visitante);
        partida.setCampeonato(campeonato);
        partida.setMandante(mandante);
        partida.setVisitante(visitante);
        partida.setRodada(request.rodada());
        partida.setDataHora(request.dataHora());
        partida.setLocal(limpar(request.local()));
        return PartidaResponse.de(partida);
    }

    /**
     * Lança o placar (regra 5): só em partida AGENDADA, que passa a FINALIZADA.
     * Gols negativos já são barrados pelo @Min(0) do DTO; a checagem aqui protege quem chama o service direto.
     */
    @Transactional
    public PartidaResponse lancarPlacar(Long id, PlacarRequest request) {
        Partida partida = buscarEntidade(id);
        exigirAgendada(partida, "lançar o placar de");
        if (request.golsMandante() < 0 || request.golsVisitante() < 0) {
            throw new RegraNegocioException("A quantidade de gols não pode ser negativa.");
        }
        partida.setGolsMandante(request.golsMandante());
        partida.setGolsVisitante(request.golsVisitante());
        partida.setStatus(StatusPartida.FINALIZADA);
        return PartidaResponse.de(partida);
    }

    /** Cancela uma partida AGENDADA (ex.: chuva, W.O. combinado). */
    @Transactional
    public PartidaResponse cancelar(Long id) {
        Partida partida = buscarEntidade(id);
        exigirAgendada(partida, "cancelar");
        partida.setStatus(StatusPartida.CANCELADA);
        return PartidaResponse.de(partida);
    }

    /** Partida FINALIZADA não é excluída, para não perder o histórico de resultados. */
    @Transactional
    public void excluir(Long id) {
        Partida partida = buscarEntidade(id);
        if (partida.getStatus() == StatusPartida.FINALIZADA) {
            throw new ConflitoException("A partida " + id
                    + " já foi finalizada e faz parte do histórico. Não é possível excluí-la.");
        }
        partidaRepository.delete(partida);
    }

    private Partida buscarEntidade(Long id) {
        return partidaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Partida", id));
    }

    /** Regra 4: o mandante tem que ser diferente do visitante. */
    private void validarTimesDiferentes(PartidaRequest request) {
        if (request.mandanteId().equals(request.visitanteId())) {
            throw new RegraNegocioException("O mandante tem que ser diferente do visitante.");
        }
    }

    /** Regra 4: mandante e visitante precisam ter inscrição CONFIRMADA no campeonato da partida. */
    private void exigirInscritos(Campeonato campeonato, Time... times) {
        for (Time time : times) {
            if (!inscricaoRepository.existsByCampeonatoIdAndTimeIdAndStatus(
                    campeonato.getId(), time.getId(), StatusInscricao.CONFIRMADA)) {
                throw new RegraNegocioException("O time '" + time.getNome()
                        + "' não tem inscrição confirmada no campeonato '" + campeonato.getNome() + "'.");
            }
        }
    }

    private void exigirAgendada(Partida partida, String acao) {
        if (partida.getStatus() != StatusPartida.AGENDADA) {
            throw new RegraNegocioException("Só é possível " + acao + " uma partida AGENDADA. A partida "
                    + partida.getId() + " está " + partida.getStatus() + ".");
        }
    }

    private String limpar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
