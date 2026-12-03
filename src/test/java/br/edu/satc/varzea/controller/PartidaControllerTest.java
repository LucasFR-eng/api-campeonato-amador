package br.edu.satc.varzea.controller;

import br.edu.satc.varzea.dto.PartidaRequest;
import br.edu.satc.varzea.dto.PartidaResponse;
import br.edu.satc.varzea.dto.PlacarRequest;
import br.edu.satc.varzea.entity.StatusPartida;
import br.edu.satc.varzea.exception.RegraNegocioException;
import br.edu.satc.varzea.service.PartidaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa a camada web de partidas: rotas, filtros, validação (400) e códigos de erro.
 * O service é mockado e o GlobalExceptionHandler entra sozinho (@RestControllerAdvice); não sobe banco.
 */
@WebMvcTest(PartidaController.class)
class PartidaControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PartidaService service;

    private PartidaResponse resposta(StatusPartida status, Integer golsMandante, Integer golsVisitante) {
        return new PartidaResponse(5L, 1L, "Copa da Várzea", 1, LocalDateTime.of(2026, 3, 8, 15, 0),
                "Campo do Rio Maina", 10L, "Unidos da Vila", 20L, "Juventude do Bairro",
                golsMandante, golsVisitante, status);
    }

    @Test
    void listarRepassaOsTresFiltros() throws Exception {
        when(service.listar(eq(1L), eq(2), eq(StatusPartida.FINALIZADA), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(resposta(StatusPartida.FINALIZADA, 2, 1))));

        mvc.perform(get("/partidas").param("campeonatoId", "1").param("rodada", "2").param("status", "FINALIZADA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("FINALIZADA"))
                .andExpect(jsonPath("$.content[0].golsMandante").value(2));

        verify(service).listar(eq(1L), eq(2), eq(StatusPartida.FINALIZADA), any(Pageable.class));
    }

    @Test
    void listarComStatusInvalidoVira400() throws Exception {
        mvc.perform(get("/partidas").param("status", "ADIADA"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Valor 'ADIADA' inválido para o parâmetro 'status'."));
    }

    @Test
    void criarDevolve201ComLocation() throws Exception {
        when(service.criar(any(PartidaRequest.class))).thenReturn(resposta(StatusPartida.AGENDADA, null, null));

        mvc.perform(post("/partidas").contentType(MediaType.APPLICATION_JSON).content("""
                        {"campeonatoId":1,"mandanteId":10,"visitanteId":20,"rodada":1,
                         "dataHora":"2026-03-08T15:00:00","local":"Campo do Rio Maina"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/partidas/5"))
                .andExpect(jsonPath("$.status").value("AGENDADA"));
    }

    @Test
    void criarSemCamposObrigatoriosVira400() throws Exception {
        mvc.perform(post("/partidas").contentType(MediaType.APPLICATION_JSON).content("{\"rodada\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.length()").value(5));

        verifyNoInteractions(service);
    }

    @Test
    void criarComMandanteIgualAoVisitanteVira422() throws Exception {
        when(service.criar(any(PartidaRequest.class)))
                .thenThrow(new RegraNegocioException("O mandante tem que ser diferente do visitante."));

        mvc.perform(post("/partidas").contentType(MediaType.APPLICATION_JSON).content("""
                        {"campeonatoId":1,"mandanteId":10,"visitanteId":10,"rodada":1,
                         "dataHora":"2026-03-08T15:00:00"}
                        """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem").value("O mandante tem que ser diferente do visitante."));
    }

    @Test
    void lancarPlacarDevolvePartidaFinalizada() throws Exception {
        when(service.lancarPlacar(eq(5L), any(PlacarRequest.class)))
                .thenReturn(resposta(StatusPartida.FINALIZADA, 3, 0));

        mvc.perform(patch("/partidas/5/placar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"golsMandante\":3,\"golsVisitante\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINALIZADA"))
                .andExpect(jsonPath("$.golsMandante").value(3));
    }

    @Test
    void lancarPlacarComGolsNegativosVira400() throws Exception {
        mvc.perform(patch("/partidas/5/placar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"golsMandante\":-1,\"golsVisitante\":2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("golsMandante"));

        verifyNoInteractions(service);
    }
}
