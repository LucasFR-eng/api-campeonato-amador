package br.edu.satc.varzea.service;

import br.edu.satc.varzea.dto.InscricaoRequest;
import br.edu.satc.varzea.dto.InscricaoResponse;
import br.edu.satc.varzea.entity.Campeonato;
import br.edu.satc.varzea.entity.Inscricao;
import br.edu.satc.varzea.entity.Modalidade;
import br.edu.satc.varzea.entity.StatusCampeonato;
import br.edu.satc.varzea.entity.StatusInscricao;
import br.edu.satc.varzea.entity.Time;
import br.edu.satc.varzea.exception.ConflitoException;
import br.edu.satc.varzea.exception.RegraNegocioException;
import br.edu.satc.varzea.repository.InscricaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InscricaoServiceTest {

    private InscricaoRepository inscricaoRepository;
    private CampeonatoService campeonatoService;
    private TimeService timeService;
    private InscricaoService inscricaoService;

    @BeforeEach
    void setUp() {
        inscricaoRepository = Mockito.mock(InscricaoRepository.class);
        campeonatoService = Mockito.mock(CampeonatoService.class);
        timeService = Mockito.mock(TimeService.class);
        inscricaoService = new InscricaoService(inscricaoRepository, campeonatoService, timeService);
    }

    private Campeonato criarCampeonato(StatusCampeonato status, int maxTimes) {
        Campeonato c = new Campeonato("Copa Várzea", Modalidade.SOCIETY, 2026,
                LocalDate.of(2026, 4, 1), null, maxTimes, status);
        ReflectionTestUtils.setField(c, "id", 1L);
        return c;
    }

    private Time criarTime() {
        Time t = new Time("Unidos do Bairro", "Criciúma", "João", "48999999999", LocalDate.of(2020, 1, 10));
        ReflectionTestUtils.setField(t, "id", 10L);
        return t;
    }

    @Test
    void criarComSucessoQuandoInscricoesAbertasEVagaDisponivel() {
        Campeonato campeonato = criarCampeonato(StatusCampeonato.INSCRICOES_ABERTAS, 8);
        Time time = criarTime();

        when(campeonatoService.buscarEntidade(1L)).thenReturn(campeonato);
        when(timeService.buscarEntidade(10L)).thenReturn(time);
        when(inscricaoRepository.existsByCampeonatoIdAndTimeId(1L, 10L)).thenReturn(false);
        when(inscricaoRepository.countByCampeonatoIdAndStatusNot(1L, StatusInscricao.CANCELADA)).thenReturn(3L);
        when(inscricaoRepository.save(any(Inscricao.class))).thenAnswer(inv -> {
            Inscricao salva = inv.getArgument(0);
            ReflectionTestUtils.setField(salva, "id", 100L);
            return salva;
        });

        InscricaoResponse resp = inscricaoService.criar(1L, new InscricaoRequest(10L, null));

        assertEquals(100L, resp.id());
        assertEquals(1L, resp.campeonatoId());
        assertEquals(10L, resp.timeId());
        assertEquals(StatusInscricao.CONFIRMADA, resp.status());
    }

    @Test
    void criarEmCampeonatoEmAndamentoLanca422() {
        when(campeonatoService.buscarEntidade(1L)).thenReturn(criarCampeonato(StatusCampeonato.EM_ANDAMENTO, 8));
        when(timeService.buscarEntidade(10L)).thenReturn(criarTime());

        assertThrows(RegraNegocioException.class,
                () -> inscricaoService.criar(1L, new InscricaoRequest(10L, null)));
        verify(inscricaoRepository, never()).save(any());
    }

    @Test
    void criarComTimeRepetidoNoMesmoCampeonatoLanca409() {
        when(campeonatoService.buscarEntidade(1L)).thenReturn(criarCampeonato(StatusCampeonato.INSCRICOES_ABERTAS, 8));
        when(timeService.buscarEntidade(10L)).thenReturn(criarTime());
        when(inscricaoRepository.existsByCampeonatoIdAndTimeId(1L, 10L)).thenReturn(true);

        assertThrows(ConflitoException.class,
                () -> inscricaoService.criar(1L, new InscricaoRequest(10L, null)));
        verify(inscricaoRepository, never()).save(any());
    }

    @Test
    void criarAcimaDoMaxTimesLanca422() {
        when(campeonatoService.buscarEntidade(1L)).thenReturn(criarCampeonato(StatusCampeonato.INSCRICOES_ABERTAS, 2));
        when(timeService.buscarEntidade(10L)).thenReturn(criarTime());
        when(inscricaoRepository.existsByCampeonatoIdAndTimeId(1L, 10L)).thenReturn(false);
        when(inscricaoRepository.countByCampeonatoIdAndStatusNot(1L, StatusInscricao.CANCELADA)).thenReturn(2L);

        assertThrows(RegraNegocioException.class,
                () -> inscricaoService.criar(1L, new InscricaoRequest(10L, null)));
        verify(inscricaoRepository, never()).save(any());
    }
}