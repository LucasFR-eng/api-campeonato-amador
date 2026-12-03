package br.edu.satc.varzea.service;

import br.edu.satc.varzea.entity.Time;
import br.edu.satc.varzea.exception.ConflitoException;
import br.edu.satc.varzea.repository.InscricaoRepository;
import br.edu.satc.varzea.repository.JogadorRepository;
import br.edu.satc.varzea.repository.PartidaRepository;
import br.edu.satc.varzea.repository.TimeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testa as regras de exclusão do {@link TimeService} (regra 6 do README) sem banco.
 */
class TimeServiceTest {

    private TimeRepository timeRepository;
    private JogadorRepository jogadorRepository;
    private PartidaRepository partidaRepository;
    private InscricaoRepository inscricaoRepository;
    private TimeService service;
    private Time time;

    @BeforeEach
    void setUp() {
        timeRepository = Mockito.mock(TimeRepository.class);
        jogadorRepository = Mockito.mock(JogadorRepository.class);
        partidaRepository = Mockito.mock(PartidaRepository.class);
        inscricaoRepository = Mockito.mock(InscricaoRepository.class);
        service = new TimeService(timeRepository, jogadorRepository, partidaRepository, inscricaoRepository);

        time = new Time("Unidos da Vila", "Criciúma", "Ana", null, null);
        when(timeRepository.findById(1L)).thenReturn(Optional.of(time));
    }

    @Test
    void excluirTimeComPartidasLanca409() {
        when(partidaRepository.existsByMandanteIdOrVisitanteId(1L, 1L)).thenReturn(true);

        ConflitoException ex = assertThrows(ConflitoException.class, () -> service.excluir(1L));

        assertTrue(ex.getMessage().contains("partidas"));
        verify(timeRepository, never()).delete(any(Time.class));
    }

    @Test
    void excluirTimeComPartidasEJogadoresAvisaDasPartidas() {
        when(partidaRepository.existsByMandanteIdOrVisitanteId(1L, 1L)).thenReturn(true);
        when(jogadorRepository.existsByTimeId(1L)).thenReturn(true);

        ConflitoException ex = assertThrows(ConflitoException.class, () -> service.excluir(1L));

        assertTrue(ex.getMessage().contains("partidas"));
    }

    @Test
    void excluirTimeComJogadoresLanca409() {
        when(jogadorRepository.existsByTimeId(1L)).thenReturn(true);

        assertThrows(ConflitoException.class, () -> service.excluir(1L));
        verify(timeRepository, never()).delete(any(Time.class));
    }

    @Test
    void excluirTimeSemJogadoresNemPartidasRemove() {
        service.excluir(1L);

        verify(timeRepository).delete(time);
    }

    @Test
    void excluirTimeComInscricoesLanca409() {
        when(inscricaoRepository.existsByTimeId(1L)).thenReturn(true);

        ConflitoException ex = assertThrows(ConflitoException.class, () -> service.excluir(1L));

        assertTrue(ex.getMessage().contains("inscrito"));
        verify(timeRepository, never()).delete(any(Time.class));
    }
}
