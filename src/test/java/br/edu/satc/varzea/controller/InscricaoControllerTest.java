package br.edu.satc.varzea.controller;

import br.edu.satc.varzea.dto.InscricaoRequest;
import br.edu.satc.varzea.dto.InscricaoResponse;
import br.edu.satc.varzea.entity.StatusInscricao;
import br.edu.satc.varzea.exception.ConflitoException;
import br.edu.satc.varzea.service.IdempotenciaInscricaoService;
import br.edu.satc.varzea.service.InscricaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa o POST de inscrição com e sem o cabeçalho Idempotency-Key (carta-desafio, issue #1).
 */
@WebMvcTest(InscricaoController.class)
class InscricaoControllerTest {

    private static final String CORPO = "{\"timeId\": 10}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private InscricaoService inscricaoService;

    @MockitoBean
    private IdempotenciaInscricaoService idempotenciaService;

    private final InscricaoResponse resposta = new InscricaoResponse(7L, 1L, "Copa da Várzea", 10L,
            "Unidos da Vila", LocalDateTime.of(2026, 12, 3, 19, 0), StatusInscricao.PENDENTE);

    @Test
    void semCabecalhoSegueOFluxoNormal() throws Exception {
        when(inscricaoService.inscrever(1L, new InscricaoRequest(10L))).thenReturn(resposta);

        mvc.perform(post("/campeonatos/1/inscricoes").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/inscricoes/7"))
                .andExpect(header().doesNotExist("Idempotent-Replayed"))
                .andExpect(jsonPath("$.id").value(7));

        verify(idempotenciaService, never()).inscrever(anyString(), anyLong(), any());
    }

    @Test
    void primeiraChamadaComChaveRetorna201SemMarcaDeRepeticao() throws Exception {
        when(idempotenciaService.inscrever("abc", 1L, new InscricaoRequest(10L)))
                .thenReturn(new IdempotenciaInscricaoService.Resultado(resposta, false));

        mvc.perform(post("/campeonatos/1/inscricoes").header("Idempotency-Key", "abc")
                        .contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isCreated())
                .andExpect(header().doesNotExist("Idempotent-Replayed"))
                .andExpect(jsonPath("$.id").value(7));

        verify(inscricaoService, never()).inscrever(anyLong(), any());
    }

    @Test
    void reenvioComAMesmaChaveDevolveAMesmaRespostaMarcadaComoRepetida() throws Exception {
        when(idempotenciaService.inscrever("abc", 1L, new InscricaoRequest(10L)))
                .thenReturn(new IdempotenciaInscricaoService.Resultado(resposta, true));

        mvc.perform(post("/campeonatos/1/inscricoes").header("Idempotency-Key", "abc")
                        .contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isCreated())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(header().string("Location", "http://localhost/inscricoes/7"))
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void mesmaChaveComOutroConteudoRetorna409() throws Exception {
        when(idempotenciaService.inscrever("abc", 2L, new InscricaoRequest(10L)))
                .thenThrow(new ConflitoException("A Idempotency-Key 'abc' já foi usada para este time com outro conteúdo."));

        mvc.perform(post("/campeonatos/2/inscricoes").header("Idempotency-Key", "abc")
                        .contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}
