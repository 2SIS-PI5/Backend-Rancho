package sptech.school.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sptech.school.dto.request.EscalaRequest;
import sptech.school.dto.response.EscalaResponse;
import sptech.school.service.EscalaService;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/escala")
@RequiredArgsConstructor
public class EscalaController {
    private final EscalaService escalaService;

    @PostMapping
    public ResponseEntity<EscalaResponse> criar(@RequestBody @Valid EscalaRequest request) {

        EscalaResponse response = escalaService.criar(request);

        return ResponseEntity.status(201).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EscalaResponse> editar(@PathVariable Long id, @RequestBody @Valid EscalaRequest request) {

        EscalaResponse response = escalaService.editar(id, request);

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        escalaService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<EscalaResponse>> listar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return ResponseEntity.ok(escalaService.listarPorPeriodo(inicio, fim));
    }
}
