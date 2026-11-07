package sptech.school.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sptech.school.dto.request.AvaliacaoRequest;
import sptech.school.dto.response.AvaliacaoFuncionarioResponse;
import sptech.school.dto.response.AvaliacaoResponse;
import sptech.school.dto.response.AvaliacaoDetalheResponse;
import sptech.school.dto.response.AvaliacoesDetalheResponse;
import sptech.school.service.AvaliacaoService;

import java.util.List;

@RestController
@RequestMapping("/avaliacao")
@RequiredArgsConstructor
public class AvaliacaoController {
    private final AvaliacaoService avaliacaoService;

    @PostMapping("/{id}")
    public ResponseEntity<AvaliacaoResponse> avaliar(@PathVariable Long id,
                                                     @RequestBody @Valid AvaliacaoRequest request) {

        AvaliacaoResponse response = avaliacaoService.avaliar(id, request);

        return ResponseEntity.status(201).body(response);
    }

    @GetMapping
    public ResponseEntity<List<AvaliacaoFuncionarioResponse>> listar(@RequestParam(required = false) String nome) {

        return ResponseEntity.ok(avaliacaoService.listar(nome));
    }

    @GetMapping("/{funcionarioId}")
    public ResponseEntity<AvaliacoesDetalheResponse> listarDetalhes(@PathVariable Long funcionarioId,
            @RequestParam(required = false) Integer nota,
            @RequestParam(defaultValue = "false") boolean comComentarios) {
        return ResponseEntity.ok(avaliacaoService.listarDetalhes(funcionarioId, nota, comComentarios));
    }

}
