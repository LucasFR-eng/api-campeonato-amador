package br.edu.satc.varzea.controller;

import br.edu.satc.varzea.dto.InscricaoRequest;
import br.edu.satc.varzea.dto.InscricaoResponse;
import br.edu.satc.varzea.dto.InscricaoUpdateRequest;
import br.edu.satc.varzea.entity.StatusInscricao;
import br.edu.satc.varzea.service.InscricaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@Tag(name = "Inscrições")
public class InscricaoController {

    private final InscricaoService inscricaoService;

    public InscricaoController(InscricaoService inscricaoService) {
        this.inscricaoService = inscricaoService;
    }

    @GetMapping("/campeonatos/{id}/inscricoes")
    @Operation(summary = "Lista inscrições de um campeonato com paginação, ordenação e filtro por status")
    public Page<InscricaoResponse> listarPorCampeonato(
            @PathVariable Long id,
            @RequestParam(required = false) StatusInscricao status,
            @ParameterObject @PageableDefault(sort = "dataInscricao", direction = Sort.Direction.ASC)
            Pageable pageable) {
        return inscricaoService.listarPorCampeonato(id, status, pageable);
    }

    @PostMapping("/campeonatos/{id}/inscricoes")
    @Operation(summary = "Inscreve um time em um campeonato com inscrições abertas")
    public ResponseEntity<InscricaoResponse> criar(@PathVariable Long id,
                                                   @Valid @RequestBody InscricaoRequest request) {
        InscricaoResponse criado = inscricaoService.criar(id, request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/inscricoes/{inscricaoId}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping("/inscricoes/{id}")
    @Operation(summary = "Busca uma inscrição pelo id")
    public InscricaoResponse buscar(@PathVariable Long id) {
        return inscricaoService.buscar(id);
    }

    @PutMapping("/inscricoes/{id}")
    @Operation(summary = "Atualiza a situação (ou o time) de uma inscrição")
    public InscricaoResponse atualizar(@PathVariable Long id,
                                       @Valid @RequestBody InscricaoUpdateRequest request) {
        return inscricaoService.atualizar(id, request);
    }

    @DeleteMapping("/inscricoes/{id}")
    @Operation(summary = "Exclui uma inscrição")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        inscricaoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}