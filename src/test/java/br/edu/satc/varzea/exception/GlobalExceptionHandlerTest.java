package br.edu.satc.varzea.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Confere o formato de {@link ApiErro} para cada tipo de erro, sem subir banco nem contexto Spring.
 */
class GlobalExceptionHandlerTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new ControllerFalso())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void recursoNaoEncontradoVira404() throws Exception {
        mvc.perform(get("/teste/nao-encontrado/7"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Time com id 7 não encontrado(a)."))
                .andExpect(jsonPath("$.caminho").value("/teste/nao-encontrado/7"))
                .andExpect(jsonPath("$.campos").doesNotExist());
    }

    @Test
    void conflitoVira409() throws Exception {
        mvc.perform(get("/teste/conflito"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value("Já existe um time com esse nome."));
    }

    @Test
    void regraNegocioVira422() throws Exception {
        mvc.perform(get("/teste/regra"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void validacaoVira400ComCampos() throws Exception {
        mvc.perform(post("/teste/validacao").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("nome"));
    }

    @Test
    void jsonInvalidoVira400() throws Exception {
        mvc.perform(post("/teste/validacao").contentType(MediaType.APPLICATION_JSON).content("{nome"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Corpo da requisição ausente ou com JSON inválido."));
    }

    @Test
    void idComTipoErradoVira400() throws Exception {
        mvc.perform(get("/teste/nao-encontrado/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void erroInesperadoVira500SemDetalhesInternos() throws Exception {
        mvc.perform(get("/teste/inesperado"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensagem").value("Erro interno. Tente novamente mais tarde."));
    }

    record Entrada(@NotBlank String nome) {
    }

    @RestController
    static class ControllerFalso {

        @GetMapping("/teste/nao-encontrado/{id}")
        void naoEncontrado(@PathVariable Long id) {
            throw new RecursoNaoEncontradoException("Time", id);
        }

        @GetMapping("/teste/conflito")
        void conflito() {
            throw new ConflitoException("Já existe um time com esse nome.");
        }

        @GetMapping("/teste/regra")
        void regra() {
            throw new RegraNegocioException("Campeonato não está com inscrições abertas.");
        }

        @PostMapping("/teste/validacao")
        void validacao(@Valid @RequestBody Entrada entrada) {
        }

        @GetMapping("/teste/inesperado")
        void inesperado() {
            throw new IllegalStateException("detalhe interno que não deve vazar");
        }
    }
}
