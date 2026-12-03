package br.edu.satc.varzea.service;

import br.edu.satc.varzea.dto.InscricaoRequest;
import br.edu.satc.varzea.dto.InscricaoResponse;
import br.edu.satc.varzea.entity.IdempotenciaInscricao;
import br.edu.satc.varzea.entity.StatusInscricao;
import br.edu.satc.varzea.exception.ConflitoException;
import br.edu.satc.varzea.exception.RegraNegocioException;
import br.edu.satc.varzea.exception.RequisicaoInvalidaException;
import br.edu.satc.varzea.repository.IdempotenciaInscricaoRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testa os critérios de aceite da carta-desafio (issue #1) no {@link IdempotenciaInscricaoService}, sem banco.
 */
class IdempotenciaInscricaoServiceTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 3, 19, 0);
    private static final String CHAVE = "f1c8c7a0-pedido-1";

    private IdempotenciaInscricaoRepository repository;
    private InscricaoService inscricaoService;
    private ObjectMapper objectMapper;
    private IdempotenciaInscricaoService service;

    private final InscricaoResponse respostaOriginal = new InscricaoResponse(7L, 1L, "Copa da Várzea", 10L,
            "Unidos da Vila", LocalDateTime.of(2026, 12, 3, 18, 59, 30), StatusInscricao.PENDENTE);

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(IdempotenciaInscricaoRepository.class);
        inscricaoService = Mockito.mock(InscricaoService.class);
        objectMapper = new ObjectMapper().findAndRegisterModules();
        Clock relogio = Clock.fixed(AGORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new IdempotenciaInscricaoService(repository, inscricaoService, objectMapper, relogio,
                Duration.ofHours(24));
    }

    private IdempotenciaInscricao registroSalvo(Long campeonatoId) throws Exception {
        String hash = IdempotenciaInscricaoService.hashDoPayload(campeonatoId, new InscricaoRequest(10L));
        return new IdempotenciaInscricao(CHAVE, 10L, campeonatoId, hash,
                objectMapper.writeValueAsString(respostaOriginal), 7L, AGORA.minusMinutes(1), AGORA.plusHours(23));
    }

    @Test
    void primeiraChamadaInscreveEGuardaARespostaComExpiracao() {
        when(inscricaoService.inscrever(1L, new InscricaoRequest(10L))).thenReturn(respostaOriginal);

        IdempotenciaInscricaoService.Resultado resultado = service.inscrever(CHAVE, 1L, new InscricaoRequest(10L));

        assertFalse(resultado.repetida());
        assertEquals(respostaOriginal, resultado.resposta());
        ArgumentCaptor<IdempotenciaInscricao> salvo = ArgumentCaptor.forClass(IdempotenciaInscricao.class);
        verify(repository).save(salvo.capture());
        assertEquals(CHAVE, salvo.getValue().getChave());
        assertEquals(10L, salvo.getValue().getTimeId());
        assertEquals(7L, salvo.getValue().getInscricaoId());
        assertEquals(AGORA.plusHours(24), salvo.getValue().getExpiraEm());
    }

    @Test
    void mesmaChaveEMesmoPayloadDevolveAMesmaRespostaSemCriarOutraInscricao() throws Exception {
        when(repository.findByChaveAndTimeId(CHAVE, 10L)).thenReturn(Optional.of(registroSalvo(1L)));

        IdempotenciaInscricaoService.Resultado resultado = service.inscrever(CHAVE, 1L, new InscricaoRequest(10L));

        assertTrue(resultado.repetida());
        assertEquals(respostaOriginal, resultado.resposta());
        verify(inscricaoService, never()).inscrever(anyLong(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void mesmaChaveComPayloadDiferenteLanca409SemAlterarOOriginal() throws Exception {
        when(repository.findByChaveAndTimeId(CHAVE, 10L)).thenReturn(Optional.of(registroSalvo(1L)));

        // mesmo time, mesma chave, mas agora para o campeonato 2
        ConflitoException ex = assertThrows(ConflitoException.class,
                () -> service.inscrever(CHAVE, 2L, new InscricaoRequest(10L)));

        assertTrue(ex.getMessage().contains(CHAVE));
        verify(inscricaoService, never()).inscrever(anyLong(), any());
        verify(repository, never()).save(any());
        verify(repository, never()).delete(any());
    }

    @Test
    void chavesVencidasSaoRemovidasAntesDaBusca() {
        when(inscricaoService.inscrever(1L, new InscricaoRequest(10L))).thenReturn(respostaOriginal);

        service.inscrever(CHAVE, 1L, new InscricaoRequest(10L));

        verify(repository).removerExpiradas(AGORA);
    }

    @Test
    void falhaNaInscricaoNaoGuardaAChave() {
        when(inscricaoService.inscrever(1L, new InscricaoRequest(10L)))
                .thenThrow(new RegraNegocioException("O campeonato já atingiu o limite."));

        assertThrows(RegraNegocioException.class, () -> service.inscrever(CHAVE, 1L, new InscricaoRequest(10L)));
        verify(repository, never()).save(any());
    }

    @Test
    void chaveEmBrancoOuLongaDemaisLanca400() {
        assertThrows(RequisicaoInvalidaException.class, () -> service.inscrever("  ", 1L, new InscricaoRequest(10L)));
        assertThrows(RequisicaoInvalidaException.class,
                () -> service.inscrever("x".repeat(101), 1L, new InscricaoRequest(10L)));
        verify(inscricaoService, never()).inscrever(anyLong(), any());
    }

    @Test
    void hashMudaComOCampeonatoEComOTime() {
        String base = IdempotenciaInscricaoService.hashDoPayload(1L, new InscricaoRequest(10L));

        assertEquals(base, IdempotenciaInscricaoService.hashDoPayload(1L, new InscricaoRequest(10L)));
        assertFalse(base.equals(IdempotenciaInscricaoService.hashDoPayload(2L, new InscricaoRequest(10L))));
        assertFalse(base.equals(IdempotenciaInscricaoService.hashDoPayload(1L, new InscricaoRequest(20L))));
    }
}
