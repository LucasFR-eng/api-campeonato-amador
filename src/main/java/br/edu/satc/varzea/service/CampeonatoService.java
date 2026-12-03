package br.edu.satc.varzea.service;

import br.edu.satc.varzea.dto.CampeonatoRequest;
import br.edu.satc.varzea.dto.CampeonatoResponse;
import br.edu.satc.varzea.entity.Campeonato;
import br.edu.satc.varzea.entity.Modalidade;
import br.edu.satc.varzea.entity.StatusInscricao;
import br.edu.satc.varzea.entity.StatusCampeonato;
import br.edu.satc.varzea.entity.StatusInscricao;
import br.edu.satc.varzea.exception.ConflitoException;
import br.edu.satc.varzea.exception.RecursoNaoEncontradoException;
import br.edu.satc.varzea.exception.RegraNegocioException;
import br.edu.satc.varzea.repository.CampeonatoRepository;
import br.edu.satc.varzea.repository.InscricaoRepository;
import br.edu.satc.varzea.repository.PartidaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static br.edu.satc.varzea.repository.CampeonatoRepository.comStatus;
import static br.edu.satc.varzea.repository.CampeonatoRepository.daModalidade;
import static br.edu.satc.varzea.repository.CampeonatoRepository.daTemporada;
import static br.edu.satc.varzea.repository.CampeonatoRepository.nomeContem;

@Service
public class CampeonatoService {

    private final CampeonatoRepository campeonatoRepository;
    private final PartidaRepository partidaRepository;
    private final InscricaoRepository inscricaoRepository;

    public CampeonatoService(CampeonatoRepository campeonatoRepository, PartidaRepository partidaRepository,
                             InscricaoRepository inscricaoRepository) {
        this.campeonatoRepository = campeonatoRepository;
        this.partidaRepository = partidaRepository;
        this.inscricaoRepository = inscricaoRepository;
    }

    @Transactional(readOnly = true)
    public Page<CampeonatoResponse> listar(String nome, Modalidade modalidade, StatusCampeonato status,
                                           Integer temporada, Pageable pageable) {
        return campeonatoRepository.findAll(nomeContem(nome).and(daModalidade(modalidade))
                        .and(comStatus(status)).and(daTemporada(temporada)), pageable)
                .map(CampeonatoResponse::de);
    }

    @Transactional(readOnly = true)
    public CampeonatoResponse buscar(Long id) {
        return CampeonatoResponse.de(buscarEntidade(id));
    }

    @Transactional
    public CampeonatoResponse criar(CampeonatoRequest request) {
        String nome = request.nome().trim();
        validarDatas(request);
        if (campeonatoRepository.existsByNomeIgnoreCaseAndTemporada(nome, request.temporada())) {
            throw nomeDuplicado(nome, request.temporada());
        }
        StatusCampeonato status = request.status() != null ? request.status() : StatusCampeonato.INSCRICOES_ABERTAS;
        Campeonato campeonato = new Campeonato(nome, request.modalidade(), request.temporada(),
                request.dataInicio(), request.dataFim(), request.maxTimes(), status);
        return CampeonatoResponse.de(campeonatoRepository.save(campeonato));
    }

    @Transactional
    public CampeonatoResponse atualizar(Long id, CampeonatoRequest request) {
        Campeonato campeonato = buscarEntidade(id);
        String nome = request.nome().trim();
        validarDatas(request);
        if (campeonatoRepository.existsByNomeIgnoreCaseAndTemporadaAndIdNot(nome, request.temporada(), id)) {
            throw nomeDuplicado(nome, request.temporada());
        }
        long inscritosAtivos = inscricaoRepository.countByCampeonatoIdAndStatusNot(id, StatusInscricao.CANCELADA);
        if (request.maxTimes() < inscritosAtivos) {
            throw new RegraNegocioException("O limite máximo de times (" + request.maxTimes()
                    + ") não pode ser menor que o número de times já inscritos (" + inscritosAtivos + ").");
        }
        if (request.status() != null) {
            validarTransicao(campeonato.getStatus(), request.status());
            campeonato.setStatus(request.status());
        }
        long inscritos = inscricaoRepository.countByCampeonatoIdAndStatusNot(id, StatusInscricao.CANCELADA);
        if (request.maxTimes() < inscritos) {
            throw new RegraNegocioException("O campeonato já tem " + inscritos
                    + " times inscritos; maxTimes não pode ser menor que isso.");
        }
        campeonato.setNome(nome);
        campeonato.setModalidade(request.modalidade());
        campeonato.setTemporada(request.temporada());
        campeonato.setDataInicio(request.dataInicio());
        campeonato.setDataFim(request.dataFim());
        campeonato.setMaxTimes(request.maxTimes());
        return CampeonatoResponse.de(campeonato);
    }

    @Transactional
    public void excluir(Long id) {
        Campeonato campeonato = buscarEntidade(id);
        // Campeonato com partidas não é excluído, para não perder o histórico de jogos e resultados.
        // Usa os repositories (e não PartidaService/InscricaoService) porque esses services já dependem deste.
        if (partidaRepository.existsByCampeonatoId(id)) {
            throw new ConflitoException("O campeonato '" + campeonato.getNome()
                    + "' tem partidas registradas e não pode ser excluído, para não perder o histórico.");
        }
        if (inscricaoRepository.existsByCampeonatoId(id)) {
            throw new ConflitoException("O campeonato '" + campeonato.getNome()
                    + "' tem times inscritos. Exclua as inscrições antes.");
        }
        campeonatoRepository.delete(campeonato);
    }

    /** Usado também por outros services (Inscrição, Partida) para carregar o campeonato. */
    @Transactional(readOnly = true)
    public Campeonato buscarEntidade(Long id) {
        return campeonatoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Campeonato", id));
    }

    private void validarDatas(CampeonatoRequest request) {
        if (request.dataFim() != null && request.dataFim().isBefore(request.dataInicio())) {
            throw new RegraNegocioException("A data de fim não pode ser anterior à data de início.");
        }
    }

    private void validarTransicao(StatusCampeonato atual, StatusCampeonato novo) {
        if (novo.ordinal() < atual.ordinal()) {
            throw new RegraNegocioException("Não é possível voltar o status do campeonato de "
                    + atual + " para " + novo + ".");
        }
    }

    private ConflitoException nomeDuplicado(String nome, Integer temporada) {
        return new ConflitoException("Já existe um campeonato '" + nome + "' na temporada " + temporada + ".");
    }
}