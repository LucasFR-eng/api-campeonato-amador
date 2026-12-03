package br.edu.satc.varzea.controller;

import br.edu.satc.varzea.dto.CampeonatoRequest;
import br.edu.satc.varzea.dto.CampeonatoResponse;
import br.edu.satc.varzea.entity.Modalidade;
import br.edu.satc.varzea.entity.StatusCampeonato;
import br.edu.satc.varzea.service.CampeonatoService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/campeonatos")
@Tag(name = "Campeonatos")
public class CampeonatoController {

    private final CampeonatoService campeonatoService;

    public CampeonatoController(CampeonatoService campeonatoService) {
        this.campeonatoService = campeonatoService;
    }

    @GetMapping
    @Operation(summary = "Lista campeonatos com paginação, ordenação e filtros por nome, modalidade, status e temporada")
    public Page<CampeonatoResponse> listar(@RequestParam(required = false) String nome,
                                           @RequestParam(required = false) Modalidade modalidade,
                                           @RequestParam(required = false) StatusCampeonato status,
                                           @RequestParam(required = false) Integer temporada,
                                           @ParameterObject @PageableDefault(sort = "dataInicio", direction = Sort.Direction.DESC)
                                           Pageable pageable) {
        return campeonatoService.listar(nome, modalidade, status, temporada, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um campeonato pelo id")
    public CampeonatoResponse buscar(@PathVariable Long id) {
        return campeonatoService.buscar(id);
    }

    @PostMapping
    @Operation(summary = "Cadastra um campeonato (status padrão INSCRICOES_ABERTAS)")
    public ResponseEntity<CampeonatoResponse> criar(@Valid @RequestBody CampeonatoRequest request) {
        CampeonatoResponse criado = campeonatoService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um campeonato; o status só pode avançar")
    public CampeonatoResponse atualizar(@PathVariable Long id, @Valid @RequestBody CampeonatoRequest request) {
        return campeonatoService.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui um campeonato")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        campeonatoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
