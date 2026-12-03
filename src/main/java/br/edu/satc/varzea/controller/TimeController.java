package br.edu.satc.varzea.controller;

import br.edu.satc.varzea.dto.TimeRequest;
import br.edu.satc.varzea.dto.TimeResponse;
import br.edu.satc.varzea.service.TimeService;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/times")
@Tag(name = "Times")
public class TimeController {

    private final TimeService timeService;

    public TimeController(TimeService timeService) {
        this.timeService = timeService;
    }

    @GetMapping
    @Operation(summary = "Lista times com paginação, ordenação e filtros por nome e cidade")
    public Page<TimeResponse> listar(@RequestParam(required = false) String nome,
                                     @RequestParam(required = false) String cidade,
                                     @ParameterObject @PageableDefault(sort = "nome") Pageable pageable) {
        return timeService.listar(nome, cidade, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um time pelo id")
    public TimeResponse buscar(@PathVariable Long id) {
        return timeService.buscar(id);
    }

    @PostMapping
    @Operation(summary = "Cadastra um time (nome único)")
    public ResponseEntity<TimeResponse> criar(@Valid @RequestBody TimeRequest request) {
        TimeResponse criado = timeService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um time")
    public TimeResponse atualizar(@PathVariable Long id, @Valid @RequestBody TimeRequest request) {
        return timeService.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui um time sem jogadores nem partidas")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        timeService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
