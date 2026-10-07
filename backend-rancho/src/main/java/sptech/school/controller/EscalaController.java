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
}
