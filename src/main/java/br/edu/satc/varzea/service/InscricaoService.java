package br.edu.satc.varzea.service;

import br.edu.satc.varzea.dto.InscricaoRequest;
import br.edu.satc.varzea.dto.InscricaoResponse;
import br.edu.satc.varzea.dto.InscricaoStatusRequest;
import br.edu.satc.varzea.entity.Campeonato;
import br.edu.satc.varzea.entity.Inscricao;
import br.edu.satc.varzea.entity.StatusCampeonato;
import br.edu.satc.varzea.entity.StatusInscricao;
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

import static br.edu.satc.varzea.repository.InscricaoRepository.comStatus;
import static br.edu.satc.varzea.repository.InscricaoRepository.doCampeonato;

@Service
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final PartidaRepository partidaRepository;
    private final CampeonatoService campeonatoService;
    private final TimeService timeService;

    public InscricaoService(InscricaoRepository inscricaoRepository, PartidaRepository partidaRepository,
                            CampeonatoService campeonatoService, TimeService timeService) {
        this.inscricaoRepository = inscricaoRepository;
        this.partidaRepository = partidaRepository;
        this.campeonatoService = campeonatoService;
        this.timeService = timeService;
    }

    @Transactional(readOnly = true)
    public Page<InscricaoResponse> listarDoCampeonato(Long campeonatoId, StatusInscricao status, Pageable pageable) {
        campeonatoService.buscarEntidade(campeonatoId); // 404 se o campeonato não existir
        return inscricaoRepository.findAll(doCampeonato(campeonatoId).and(comStatus(status)), pageable)
                .map(InscricaoResponse::de);
    }

    @Transactional(readOnly = true)
    public InscricaoResponse buscar(Long id) {
        return InscricaoResponse.de(buscarEntidade(id));
    }

    /**
     * Regra 3: só se inscreve em campeonato com INSCRICOES_ABERTAS e sem passar do limite de maxTimes.
     * A inscrição nasce PENDENTE e ocupa uma vaga até ser cancelada.
     */
    @Transactional
    public InscricaoResponse inscrever(Long campeonatoId, InscricaoRequest request) {
        Campeonato campeonato = campeonatoService.buscarEntidade(campeonatoId);
        Time time = timeService.buscarEntidade(request.timeId());
        if (campeonato.getStatus() != StatusCampeonato.INSCRICOES_ABERTAS) {
            throw new RegraNegocioException("O campeonato '" + campeonato.getNome()
                    + "' não está com inscrições abertas (status atual: " + campeonato.getStatus() + ").");
        }
        if (inscricaoRepository.existsByCampeonatoIdAndTimeId(campeonatoId, time.getId())) {
            throw new ConflitoException("O time '" + time.getNome() + "' já está inscrito no campeonato '"
                    + campeonato.getNome() + "'.");
        }
        long ocupadas = inscricaoRepository.countByCampeonatoIdAndStatusNot(campeonatoId, StatusInscricao.CANCELADA);
        if (ocupadas >= campeonato.getMaxTimes()) {
            throw new RegraNegocioException("O campeonato '" + campeonato.getNome() + "' já atingiu o limite de "
                    + campeonato.getMaxTimes() + " times.");
        }
        return InscricaoResponse.de(inscricaoRepository.save(new Inscricao(campeonato, time)));
    }

    /**
     * Confirma ou cancela. Transições válidas: PENDENTE → CONFIRMADA, PENDENTE → CANCELADA,
     * CONFIRMADA → CANCELADA. Uma inscrição CANCELADA não volta, porque liberou a vaga.
     */
    @Transactional
    public InscricaoResponse atualizarStatus(Long id, InscricaoStatusRequest request) {
        Inscricao inscricao = buscarEntidade(id);
        StatusInscricao atual = inscricao.getStatus();
        StatusInscricao novo = request.status();
        boolean valida = (atual == StatusInscricao.PENDENTE && novo != StatusInscricao.PENDENTE)
                || (atual == StatusInscricao.CONFIRMADA && novo == StatusInscricao.CANCELADA);
        if (!valida) {
            throw new RegraNegocioException("Não é possível mudar a inscrição de " + atual + " para " + novo + ".");
        }
        inscricao.setStatus(novo);
        return InscricaoResponse.de(inscricao);
    }

    /** Inscrição de time que já jogou no campeonato não é excluída, para não perder o histórico. */
    @Transactional
    public void excluir(Long id) {
        Inscricao inscricao = buscarEntidade(id);
        Long campeonatoId = inscricao.getCampeonato().getId();
        Long timeId = inscricao.getTime().getId();
        if (partidaRepository.timeJogouNoCampeonato(campeonatoId, timeId)) {
            throw new ConflitoException("O time '" + inscricao.getTime().getNome()
                    + "' já tem partidas neste campeonato. Cancele a inscrição em vez de excluí-la.");
        }
        inscricaoRepository.delete(inscricao);
    }

    private Inscricao buscarEntidade(Long id) {
        return inscricaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição", id));
    }
}
