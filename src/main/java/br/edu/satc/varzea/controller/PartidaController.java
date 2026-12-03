package br.edu.satc.varzea.controller;

import br.edu.satc.varzea.dto.PartidaRequest;
import br.edu.satc.varzea.dto.PartidaResponse;
import br.edu.satc.varzea.dto.PlacarRequest;
import br.edu.satc.varzea.entity.StatusPartida;
import br.edu.satc.varzea.service.PartidaService;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/partidas")
@Tag(name = "Partidas", description = "Tabela de jogos e resultados dos campeonatos")
public class PartidaController {

    private final PartidaService partidaService;

    public PartidaController(PartidaService partidaService) {
        this.partidaService = partidaService;
    }

    @GetMapping
    @Operation(summary = "Lista partidas com paginação, ordenação e filtros por campeonato, rodada e status")
    public Page<PartidaResponse> listar(@Parameter(description = "Id do campeonato") @RequestParam(required = false) Long campeonatoId,
                                        @Parameter(description = "Número da rodada") @RequestParam(required = false) Integer rodada,
                                        @RequestParam(required = false) StatusPartida status,
                                        @ParameterObject @PageableDefault(sort = {"rodada", "dataHora"}) Pageable pageable) {
        return partidaService.listar(campeonatoId, rodada, status, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma partida pelo id")
    public PartidaResponse buscar(@PathVariable Long id) {
        return partidaService.buscar(id);
    }

    @PostMapping
    @Operation(summary = "Agenda uma partida (status AGENDADA; mandante diferente do visitante)")
    public ResponseEntity<PartidaResponse> criar(@Valid @RequestBody PartidaRequest request) {
        PartidaResponse criada = partidaService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Remarca uma partida AGENDADA (times, rodada, data e local)")
    public PartidaResponse atualizar(@PathVariable Long id, @Valid @RequestBody PartidaRequest request) {
        return partidaService.atualizar(id, request);
    }

    @PatchMapping("/{id}/placar")
    @Operation(summary = "Lança o placar de uma partida AGENDADA, que passa a FINALIZADA (gols não negativos)")
    public PartidaResponse lancarPlacar(@PathVariable Long id, @Valid @RequestBody PlacarRequest request) {
        return partidaService.lancarPlacar(id, request);
    }

    @PatchMapping("/{id}/cancelar")
    @Operation(summary = "Cancela uma partida AGENDADA")
    public PartidaResponse cancelar(@PathVariable Long id) {
        return partidaService.cancelar(id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui uma partida que ainda não foi finalizada")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        partidaService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
