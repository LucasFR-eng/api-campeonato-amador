package br.edu.satc.varzea.service;

import br.edu.satc.varzea.dto.InscricaoRequest;
import br.edu.satc.varzea.dto.InscricaoResponse;
import br.edu.satc.varzea.dto.InscricaoStatusRequest;
import br.edu.satc.varzea.entity.Campeonato;
import br.edu.satc.varzea.entity.Inscricao;
import br.edu.satc.varzea.entity.Modalidade;
import br.edu.satc.varzea.entity.StatusCampeonato;
import br.edu.satc.varzea.entity.StatusInscricao;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testa as regras do {@link InscricaoService} (regra 3 do README) com repositórios e services mockados.
 */
class InscricaoServiceTest {

    private InscricaoRepository repository;
    private PartidaRepository partidaRepository;
    private CampeonatoService campeonatoService;
    private TimeService timeService;
    private InscricaoService service;

    private Campeonato campeonato;
    private Time time;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(InscricaoRepository.class);
        partidaRepository = Mockito.mock(PartidaRepository.class);
        campeonatoService = Mockito.mock(CampeonatoService.class);
        timeService = Mockito.mock(TimeService.class);
        service = new InscricaoService(repository, partidaRepository, campeonatoService, timeService);

        campeonato = comId(new Campeonato("Copa da Várzea", Modalidade.CAMPO, 2026,
                LocalDate.of(2026, 3, 1), null, 2, StatusCampeonato.INSCRICOES_ABERTAS), 1L);
        time = comId(new Time("Unidos da Vila", "Criciúma", "Ana", null, null), 10L);

        when(campeonatoService.buscarEntidade(1L)).thenReturn(campeonato);
        when(timeService.buscarEntidade(10L)).thenReturn(time);
        when(repository.save(any(Inscricao.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static <T> T comId(T entidade, Long id) {
        ReflectionTestUtils.setField(entidade, "id", id);
        return entidade;
    }

    private Inscricao inscricaoCom(StatusInscricao status) {
        Inscricao inscricao = comId(new Inscricao(campeonato, time), 5L);
        inscricao.setStatus(status);
        when(repository.findById(5L)).thenReturn(Optional.of(inscricao));
        return inscricao;
    }

    @Test
    void inscreverNascePendenteComData() {
        InscricaoResponse resposta = service.inscrever(1L, new InscricaoRequest(10L));

        assertEquals(StatusInscricao.PENDENTE, resposta.status());
        assertEquals("Unidos da Vila", resposta.timeNome());
        assertNotNull(resposta.dataInscricao());
    }

    @Test
    void inscreverComInscricoesFechadasLanca422() {
        campeonato.setStatus(StatusCampeonato.EM_ANDAMENTO);

        assertThrows(RegraNegocioException.class, () -> service.inscrever(1L, new InscricaoRequest(10L)));
        verify(repository, never()).save(any());
    }

    @Test
    void inscreverTimeJaInscritoLanca409() {
        when(repository.existsByCampeonatoIdAndTimeId(1L, 10L)).thenReturn(true);

        assertThrows(ConflitoException.class, () -> service.inscrever(1L, new InscricaoRequest(10L)));
    }

    @Test
    void inscreverComLimiteAtingidoLanca422() {
        when(repository.countByCampeonatoIdAndStatusNot(1L, StatusInscricao.CANCELADA)).thenReturn(2L);

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.inscrever(1L, new InscricaoRequest(10L)));

        assertEquals("O campeonato 'Copa da Várzea' já atingiu o limite de 2 times.", ex.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    void inscreverTimeInexistenteLanca404() {
        when(timeService.buscarEntidade(99L)).thenThrow(new RecursoNaoEncontradoException("Time", 99L));

        assertThrows(RecursoNaoEncontradoException.class, () -> service.inscrever(1L, new InscricaoRequest(99L)));
    }

    @Test
    void confirmarInscricaoPendente() {
        inscricaoCom(StatusInscricao.PENDENTE);

        InscricaoResponse resposta = service.atualizarStatus(5L, new InscricaoStatusRequest(StatusInscricao.CONFIRMADA));

        assertEquals(StatusInscricao.CONFIRMADA, resposta.status());
    }

    @Test
    void cancelarInscricaoConfirmada() {
        inscricaoCom(StatusInscricao.CONFIRMADA);

        InscricaoResponse resposta = service.atualizarStatus(5L, new InscricaoStatusRequest(StatusInscricao.CANCELADA));

        assertEquals(StatusInscricao.CANCELADA, resposta.status());
    }

    @Test
    void reativarInscricaoCanceladaLanca422() {
        inscricaoCom(StatusInscricao.CANCELADA);

        assertThrows(RegraNegocioException.class,
                () -> service.atualizarStatus(5L, new InscricaoStatusRequest(StatusInscricao.CONFIRMADA)));
    }

    @Test
    void voltarConfirmadaParaPendenteLanca422() {
        inscricaoCom(StatusInscricao.CONFIRMADA);

        assertThrows(RegraNegocioException.class,
                () -> service.atualizarStatus(5L, new InscricaoStatusRequest(StatusInscricao.PENDENTE)));
    }

    @Test
    void excluirInscricaoDeTimeQueJaJogouLanca409() {
        Inscricao inscricao = inscricaoCom(StatusInscricao.CONFIRMADA);
        when(partidaRepository.timeJogouNoCampeonato(1L, 10L)).thenReturn(true);

        assertThrows(ConflitoException.class, () -> service.excluir(5L));
        verify(repository, never()).delete(inscricao);
    }

    @Test
    void excluirInscricaoSemPartidasRemove() {
        Inscricao inscricao = inscricaoCom(StatusInscricao.PENDENTE);

        service.excluir(5L);

        verify(repository).delete(inscricao);
    }
}
