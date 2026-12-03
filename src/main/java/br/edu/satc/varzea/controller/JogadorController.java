package br.edu.satc.varzea.controller;

import br.edu.satc.varzea.dto.JogadorRequest;
import br.edu.satc.varzea.dto.JogadorResponse;
import br.edu.satc.varzea.entity.Posicao;
import br.edu.satc.varzea.service.JogadorService;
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
@RequestMapping("/jogadores")
@Tag(name = "Jogadores")
public class JogadorController {

    private final JogadorService jogadorService;

    public JogadorController(JogadorService jogadorService) {
        this.jogadorService = jogadorService;
    }

    @GetMapping
    @Operation(summary = "Lista jogadores com paginação, ordenação e filtros por time, posição e nome")
    public Page<JogadorResponse> listar(@RequestParam(required = false) Long timeId,
                                        @RequestParam(required = false) Posicao posicao,
                                        @RequestParam(required = false) String nome,
                                        @ParameterObject @PageableDefault(sort = "nome") Pageable pageable) {
        return jogadorService.listar(timeId, posicao, nome, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um jogador pelo id")
    public JogadorResponse buscar(@PathVariable Long id) {
        return jogadorService.buscar(id);
    }

    @PostMapping
    @Operation(summary = "Cadastra um jogador em um time (CPF único, camisa única no time)")
    public ResponseEntity<JogadorResponse> criar(@Valid @RequestBody JogadorRequest request) {
        JogadorResponse criado = jogadorService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um jogador; trocar o timeId transfere o jogador de time")
    public JogadorResponse atualizar(@PathVariable Long id, @Valid @RequestBody JogadorRequest request) {
        return jogadorService.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui um jogador")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        jogadorService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
