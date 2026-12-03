package br.edu.satc.varzea.controller;

import br.edu.satc.varzea.dto.InscricaoRequest;
import br.edu.satc.varzea.dto.InscricaoResponse;
import br.edu.satc.varzea.dto.InscricaoStatusRequest;
import br.edu.satc.varzea.entity.StatusInscricao;
import br.edu.satc.varzea.service.IdempotenciaInscricaoService;
import br.edu.satc.varzea.service.InscricaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@Tag(name = "Inscrições")
public class InscricaoController {

    static final String CABECALHO_IDEMPOTENCIA = "Idempotency-Key";
    static final String CABECALHO_REPETIDA = "Idempotent-Replayed";

    private final InscricaoService inscricaoService;
    private final IdempotenciaInscricaoService idempotenciaService;

    public InscricaoController(InscricaoService inscricaoService, IdempotenciaInscricaoService idempotenciaService) {
        this.inscricaoService = inscricaoService;
        this.idempotenciaService = idempotenciaService;
    }

    @GetMapping("/campeonatos/{campeonatoId}/inscricoes")
    @Operation(summary = "Lista as inscrições de um campeonato com paginação, ordenação e filtro por status")
    public Page<InscricaoResponse> listar(@PathVariable Long campeonatoId,
                                          @RequestParam(required = false) StatusInscricao status,
                                          @ParameterObject @PageableDefault(sort = "dataInscricao") Pageable pageable) {
        return inscricaoService.listarDoCampeonato(campeonatoId, status, pageable);
    }

    @PostMapping("/campeonatos/{campeonatoId}/inscricoes")
    @Operation(summary = "Inscreve um time no campeonato (só com INSCRICOES_ABERTAS e até maxTimes)",
            description = "Com o cabeçalho Idempotency-Key, reenviar a mesma inscrição devolve a mesma resposta "
                    + "(com Idempotent-Replayed: true) sem criar outro registro; a mesma chave com outro conteúdo "
                    + "retorna 409.")
    public ResponseEntity<InscricaoResponse> inscrever(
            @PathVariable Long campeonatoId,
            @Parameter(description = "Chave única do pedido (até 100 caracteres), ex.: um UUID gerado pelo cliente")
            @RequestHeader(value = CABECALHO_IDEMPOTENCIA, required = false) String chave,
            @Valid @RequestBody InscricaoRequest request) {
        if (chave == null) {
            return criada(inscricaoService.inscrever(campeonatoId, request), false);
        }
        IdempotenciaInscricaoService.Resultado resultado = idempotenciaService.inscrever(chave, campeonatoId, request);
        return criada(resultado.resposta(), resultado.repetida());
    }

    private ResponseEntity<InscricaoResponse> criada(InscricaoResponse inscricao, boolean repetida) {
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/inscricoes/{id}").buildAndExpand(inscricao.id()).toUri();
        ResponseEntity.BodyBuilder resposta = ResponseEntity.created(location);
        if (repetida) {
            resposta.header(CABECALHO_REPETIDA, "true");
        }
        return resposta.body(inscricao);
    }

    @GetMapping("/inscricoes/{id}")
    @Operation(summary = "Busca uma inscrição pelo id")
    public InscricaoResponse buscar(@PathVariable Long id) {
        return inscricaoService.buscar(id);
    }

    @PutMapping("/inscricoes/{id}")
    @Operation(summary = "Confirma ou cancela uma inscrição")
    public InscricaoResponse atualizar(@PathVariable Long id, @Valid @RequestBody InscricaoStatusRequest request) {
        return inscricaoService.atualizarStatus(id, request);
    }

    @DeleteMapping("/inscricoes/{id}")
    @Operation(summary = "Exclui uma inscrição de time que ainda não jogou no campeonato")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        inscricaoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
