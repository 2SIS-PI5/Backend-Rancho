package sptech.school.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
import sptech.school.dto.request.AvaliacaoRequest;
import sptech.school.dto.response.AvaliacaoFuncionarioResponse;
import sptech.school.dto.response.AvaliacaoResponse;
import sptech.school.dto.response.AvaliacoesDetalheResponse;
import sptech.school.service.AvaliacaoEmailService;
import sptech.school.service.exception.EmailProcessingRejectedException;
import sptech.school.service.AvaliacaoService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/avaliacao")
@RequiredArgsConstructor
public class AvaliacaoController {
    private final AvaliacaoService avaliacaoService;
    private final AvaliacaoEmailService avaliacaoEmailService;

    // Mantenha a prévia desabilitada em produção: este endpoint ainda não tem autenticação.
    @GetMapping(value = "/email/preview", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> preview(@RequestParam(defaultValue = "true") boolean plural) {
        if (!avaliacaoEmailService.isTesteHabilitado()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
                .body(avaliacaoEmailService.preview(plural));
    }

    // Mantenha o modo de teste desabilitado em produção: este endpoint ainda não tem autenticação.
    @PostMapping("/email/processar-pendentes")
    public ResponseEntity<Map<String, Object>> processarPendentes() {
        if (!avaliacaoEmailService.isTesteHabilitado()) {
            return ResponseEntity.notFound().build();
        }
        try {
            var resultado = avaliacaoEmailService.processar(true);
            return ResponseEntity.ok(Map.of("enviados", resultado.enviados(),
                    "falhas", resultado.falhas(), "semEmail", resultado.semEmail(),
                    "semComentario", resultado.semComentario()));
        } catch (EmailProcessingRejectedException exception) {
            return ResponseEntity.status(429)
                    .body(Map.of("message", exception.getMessage()));
        }
    }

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
