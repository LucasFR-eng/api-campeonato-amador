package br.edu.satc.varzea.service;

import br.edu.satc.varzea.dto.CampeonatoRequest;
import br.edu.satc.varzea.dto.CampeonatoResponse;
import br.edu.satc.varzea.entity.Campeonato;
import br.edu.satc.varzea.entity.Modalidade;
import br.edu.satc.varzea.entity.StatusCampeonato;
import br.edu.satc.varzea.entity.StatusInscricao;
import br.edu.satc.varzea.exception.ConflitoException;
import br.edu.satc.varzea.exception.RecursoNaoEncontradoException;
import br.edu.satc.varzea.exception.RegraNegocioException;
import br.edu.satc.varzea.repository.CampeonatoRepository;
import br.edu.satc.varzea.repository.InscricaoRepository;
import br.edu.satc.varzea.repository.PartidaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testa as regras do {@link CampeonatoService} com o repositório mockado (sem banco).
 */
class CampeonatoServiceTest {

    private CampeonatoRepository repository;
    private PartidaRepository partidaRepository;
    private InscricaoRepository inscricaoRepository;
    private CampeonatoService service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(CampeonatoRepository.class);
        partidaRepository = Mockito.mock(PartidaRepository.class);
        inscricaoRepository = Mockito.mock(InscricaoRepository.class);
        service = new CampeonatoService(repository, partidaRepository, inscricaoRepository);
    }

    private CampeonatoRequest request(LocalDate inicio, LocalDate fim, StatusCampeonato status) {
        return new CampeonatoRequest("  Copa da Várzea ", Modalidade.CAMPO, 2026, inicio, fim, 8, status);
    }

    @Test
    void criarSemStatusUsaInscricoesAbertasENomeSemEspacos() {
        when(repository.save(any(Campeonato.class))).thenAnswer(inv -> inv.getArgument(0));

        CampeonatoResponse resposta = service.criar(request(LocalDate.of(2026, 3, 1), null, null));

        assertEquals("Copa da Várzea", resposta.nome());
        assertEquals(StatusCampeonato.INSCRICOES_ABERTAS, resposta.status());
    }

    @Test
    void criarComDataFimAntesDoInicioLanca422() {
        CampeonatoRequest req = request(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 2, 1), null);

        assertThrows(RegraNegocioException.class, () -> service.criar(req));
        verify(repository, never()).save(any());
    }

    @Test
    void criarComNomeDuplicadoNaTemporadaLanca409() {
        when(repository.existsByNomeIgnoreCaseAndTemporada("Copa da Várzea", 2026)).thenReturn(true);

        assertThrows(ConflitoException.class,
                () -> service.criar(request(LocalDate.of(2026, 3, 1), null, null)));
    }

    @Test
    void atualizarNaoPermiteVoltarStatus() {
        Campeonato existente = new Campeonato("Copa da Várzea", Modalidade.CAMPO, 2026,
                LocalDate.of(2026, 3, 1), null, 8, StatusCampeonato.EM_ANDAMENTO);
        when(repository.findById(1L)).thenReturn(Optional.of(existente));

        CampeonatoRequest req = request(LocalDate.of(2026, 3, 1), null, StatusCampeonato.INSCRICOES_ABERTAS);

        assertThrows(RegraNegocioException.class, () -> service.atualizar(1L, req));
    }

    @Test
    void atualizarPodeAvancarStatus() {
        Campeonato existente = new Campeonato("Copa da Várzea", Modalidade.CAMPO, 2026,
                LocalDate.of(2026, 3, 1), null, 8, StatusCampeonato.INSCRICOES_ABERTAS);
        when(repository.findById(1L)).thenReturn(Optional.of(existente));

        CampeonatoResponse resposta = service.atualizar(1L,
                request(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 6, 1), StatusCampeonato.EM_ANDAMENTO));

        assertEquals(StatusCampeonato.EM_ANDAMENTO, resposta.status());
        assertEquals(LocalDate.of(2026, 6, 1), resposta.dataFim());
    }

    @Test
    void buscarInexistenteLanca404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscar(99L));
    }

    @Test
    void excluirCampeonatoComPartidasLanca409() {
        Campeonato existente = new Campeonato("Copa da Várzea", Modalidade.CAMPO, 2026,
                LocalDate.of(2026, 3, 1), null, 8, StatusCampeonato.EM_ANDAMENTO);
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(partidaRepository.existsByCampeonatoId(1L)).thenReturn(true);

        assertThrows(ConflitoException.class, () -> service.excluir(1L));
        verify(repository, never()).delete(any(Campeonato.class));
    }

    @Test
    void excluirCampeonatoSemPartidasRemove() {
        Campeonato existente = new Campeonato("Copa da Várzea", Modalidade.CAMPO, 2026,
                LocalDate.of(2026, 3, 1), null, 8, StatusCampeonato.INSCRICOES_ABERTAS);
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(partidaRepository.existsByCampeonatoId(1L)).thenReturn(false);

        service.excluir(1L);

        verify(repository).delete(existente);
    }

    @Test
    void excluirCampeonatoComInscricoesLanca409() {
        Campeonato existente = new Campeonato("Copa da Várzea", Modalidade.CAMPO, 2026,
                LocalDate.of(2026, 3, 1), null, 8, StatusCampeonato.INSCRICOES_ABERTAS);
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(inscricaoRepository.existsByCampeonatoId(1L)).thenReturn(true);

        assertThrows(ConflitoException.class, () -> service.excluir(1L));
        verify(repository, never()).delete(any(Campeonato.class));
    }

    @Test
    void atualizarComMaxTimesMenorQueInscritosLanca422() {
        Campeonato existente = new Campeonato("Copa da Várzea", Modalidade.CAMPO, 2026,
                LocalDate.of(2026, 3, 1), null, 8, StatusCampeonato.INSCRICOES_ABERTAS);
        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(inscricaoRepository.countByCampeonatoIdAndStatusNot(1L, StatusInscricao.CANCELADA)).thenReturn(5L);
        CampeonatoRequest req = new CampeonatoRequest("Copa da Várzea", Modalidade.CAMPO, 2026,
                LocalDate.of(2026, 3, 1), null, 4, null);

        assertThrows(RegraNegocioException.class, () -> service.atualizar(1L, req));
        assertEquals(8, existente.getMaxTimes());
    }
}
