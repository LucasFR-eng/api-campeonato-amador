package br.edu.satc.varzea.service;

import br.edu.satc.varzea.dto.PartidaRequest;
import br.edu.satc.varzea.dto.PartidaResponse;
import br.edu.satc.varzea.dto.PlacarRequest;
import br.edu.satc.varzea.entity.Campeonato;
import br.edu.satc.varzea.entity.Modalidade;
import br.edu.satc.varzea.entity.Partida;
import br.edu.satc.varzea.entity.StatusCampeonato;
import br.edu.satc.varzea.entity.StatusInscricao;
import br.edu.satc.varzea.entity.StatusPartida;
import br.edu.satc.varzea.entity.Time;
import br.edu.satc.varzea.exception.ConflitoException;
import br.edu.satc.varzea.exception.RecursoNaoEncontradoException;
import br.edu.satc.varzea.exception.RegraNegocioException;
import br.edu.satc.varzea.repository.InscricaoRepository;
import br.edu.satc.varzea.repository.PartidaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testa as regras do {@link PartidaService} com repositório e services vizinhos mockados (sem banco).
 */
class PartidaServiceTest {

    private static final LocalDateTime DATA = LocalDateTime.of(2026, 3, 8, 15, 0);

    private PartidaRepository repository;
    private CampeonatoService campeonatoService;
    private TimeService timeService;
    private InscricaoRepository inscricaoRepository;
    private PartidaService service;

    private Campeonato campeonato;
    private Time mandante;
    private Time visitante;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(PartidaRepository.class);
        campeonatoService = Mockito.mock(CampeonatoService.class);
        timeService = Mockito.mock(TimeService.class);
        inscricaoRepository = Mockito.mock(InscricaoRepository.class);
        service = new PartidaService(repository, campeonatoService, timeService, inscricaoRepository);

        campeonato = comId(new Campeonato("Copa da Várzea", Modalidade.CAMPO, 2026,
                LocalDate.of(2026, 3, 1), null, 8, StatusCampeonato.EM_ANDAMENTO), 1L);
        mandante = comId(new Time("Unidos da Vila", "Criciúma", "Ana", null, null), 10L);
        visitante = comId(new Time("Juventude do Bairro", "Criciúma", "Beto", null, null), 20L);

        when(campeonatoService.buscarEntidade(1L)).thenReturn(campeonato);
        when(timeService.buscarEntidade(10L)).thenReturn(mandante);
        when(timeService.buscarEntidade(20L)).thenReturn(visitante);
        when(repository.save(any(Partida.class))).thenAnswer(inv -> inv.getArgument(0));
        // Por padrão os dois times estão com inscrição CONFIRMADA no campeonato (regra 4).
        when(inscricaoRepository.existsByCampeonatoIdAndTimeIdAndStatus(1L, 10L, StatusInscricao.CONFIRMADA))
                .thenReturn(true);
        when(inscricaoRepository.existsByCampeonatoIdAndTimeIdAndStatus(1L, 20L, StatusInscricao.CONFIRMADA))
                .thenReturn(true);
    }

    /** As entidades não têm setId; o id é gerado pelo banco. No teste, preenchemos por reflexão. */
    private static <T> T comId(T entidade, Long id) {
        ReflectionTestUtils.setField(entidade, "id", id);
        return entidade;
    }

    private PartidaRequest request(Long mandanteId, Long visitanteId) {
        return new PartidaRequest(1L, mandanteId, visitanteId, 1, DATA, "  Campo do Rio Maina ");
    }

    private Partida partidaCom(StatusPartida status) {
        Partida partida = comId(new Partida(campeonato, mandante, visitante, 1, DATA, "Campo do Rio Maina"), 5L);
        partida.setStatus(status);
        if (status == StatusPartida.FINALIZADA) {
            partida.setGolsMandante(2);
            partida.setGolsVisitante(1);
        }
        when(repository.findById(5L)).thenReturn(Optional.of(partida));
        return partida;
    }

    // ---- Criar ----

    @Test
    void criarNasceAgendadaSemPlacarELocalSemEspacos() {
        PartidaResponse resposta = service.criar(request(10L, 20L));

        assertEquals(StatusPartida.AGENDADA, resposta.status());
        assertEquals("Campo do Rio Maina", resposta.local());
        assertEquals("Unidos da Vila", resposta.mandanteNome());
        assertEquals("Juventude do Bairro", resposta.visitanteNome());
        assertNull(resposta.golsMandante());
        assertNull(resposta.golsVisitante());
    }

    @Test
    void criarComMandanteIgualAoVisitanteLanca422() {
        assertThrows(RegraNegocioException.class, () -> service.criar(request(10L, 10L)));
        verify(repository, never()).save(any());
        verify(campeonatoService, never()).buscarEntidade(any());
    }

    @Test
    void criarComTimeInexistenteLanca404() {
        when(timeService.buscarEntidade(99L)).thenThrow(new RecursoNaoEncontradoException("Time", 99L));

        assertThrows(RecursoNaoEncontradoException.class, () -> service.criar(request(10L, 99L)));
        verify(repository, never()).save(any());
    }

    // ---- Placar ----

    @Test
    void lancarPlacarEmPartidaAgendadaFinaliza() {
        partidaCom(StatusPartida.AGENDADA);

        PartidaResponse resposta = service.lancarPlacar(5L, new PlacarRequest(3, 0));

        assertEquals(StatusPartida.FINALIZADA, resposta.status());
        assertEquals(3, resposta.golsMandante());
        assertEquals(0, resposta.golsVisitante());
    }

    @Test
    void lancarPlacarEmPartidaFinalizadaLanca422() {
        partidaCom(StatusPartida.FINALIZADA);

        assertThrows(RegraNegocioException.class, () -> service.lancarPlacar(5L, new PlacarRequest(1, 1)));
    }

    @Test
    void lancarPlacarEmPartidaCanceladaLanca422() {
        partidaCom(StatusPartida.CANCELADA);

        assertThrows(RegraNegocioException.class, () -> service.lancarPlacar(5L, new PlacarRequest(1, 1)));
    }

    @Test
    void lancarPlacarComGolsNegativosLanca422ENaoFinaliza() {
        Partida partida = partidaCom(StatusPartida.AGENDADA);

        assertThrows(RegraNegocioException.class, () -> service.lancarPlacar(5L, new PlacarRequest(-1, 2)));
        assertEquals(StatusPartida.AGENDADA, partida.getStatus());
        assertNull(partida.getGolsMandante());
    }

    // ---- Atualizar, cancelar, excluir, buscar ----

    @Test
    void atualizarPartidaFinalizadaLanca422() {
        partidaCom(StatusPartida.FINALIZADA);

        assertThrows(RegraNegocioException.class, () -> service.atualizar(5L, request(10L, 20L)));
    }

    @Test
    void atualizarComMandanteIgualAoVisitanteLanca422() {
        partidaCom(StatusPartida.AGENDADA);

        assertThrows(RegraNegocioException.class, () -> service.atualizar(5L, request(20L, 20L)));
    }

    @Test
    void atualizarAgendadaTrocaRodadaEMando() {
        partidaCom(StatusPartida.AGENDADA);
        PartidaRequest req = new PartidaRequest(1L, 20L, 10L, 2, DATA.plusDays(7), null);

        PartidaResponse resposta = service.atualizar(5L, req);

        assertEquals(2, resposta.rodada());
        assertEquals(20L, resposta.mandanteId());
        assertEquals(10L, resposta.visitanteId());
        assertNull(resposta.local());
    }

    @Test
    void cancelarAgendadaMudaStatus() {
        partidaCom(StatusPartida.AGENDADA);

        assertEquals(StatusPartida.CANCELADA, service.cancelar(5L).status());
    }

    @Test
    void excluirPartidaFinalizadaLanca409() {
        Partida partida = partidaCom(StatusPartida.FINALIZADA);

        assertThrows(ConflitoException.class, () -> service.excluir(5L));
        verify(repository, never()).delete(partida);
    }

    @Test
    void excluirPartidaAgendadaRemove() {
        Partida partida = partidaCom(StatusPartida.AGENDADA);

        service.excluir(5L);

        verify(repository).delete(partida);
    }

    @Test
    void buscarInexistenteLanca404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscar(99L));
    }

    @Test
    void criarComVisitanteSemInscricaoConfirmadaLanca422() {
        when(inscricaoRepository.existsByCampeonatoIdAndTimeIdAndStatus(1L, 20L, StatusInscricao.CONFIRMADA))
                .thenReturn(false);

        RegraNegocioException ex = assertThrows(RegraNegocioException.class, () -> service.criar(request(10L, 20L)));

        assertEquals("O time 'Juventude do Bairro' não tem inscrição confirmada no campeonato 'Copa da Várzea'.",
                ex.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void atualizarComMandanteSemInscricaoConfirmadaLanca422() {
        partidaCom(StatusPartida.AGENDADA);
        when(inscricaoRepository.existsByCampeonatoIdAndTimeIdAndStatus(1L, 10L, StatusInscricao.CONFIRMADA))
                .thenReturn(false);

        assertThrows(RegraNegocioException.class, () -> service.atualizar(5L, request(10L, 20L)));
    }
}
