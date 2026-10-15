package sptech.school.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sptech.school.dto.request.FuncionarioRequest;
import sptech.school.dto.response.FuncionarioResponse;
import sptech.school.dto.response.SetorResponse;
import sptech.school.service.FuncionarioService;
import java.util.List;

@RestController
@RequestMapping("/funcionarios")
@RequiredArgsConstructor
public class FuncionarioController {

    private final FuncionarioService funcionarioService;

    @PostMapping
    public ResponseEntity<FuncionarioResponse> criar(
            @RequestBody @Valid FuncionarioRequest request) {

        FuncionarioResponse response = funcionarioService.criar(request);

        return ResponseEntity.status(201).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<FuncionarioResponse> editar(@PathVariable Long id,
            @RequestBody @Valid FuncionarioRequest request) {

        FuncionarioResponse response = funcionarioService.editar(id, request);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/desativar")
    public ResponseEntity<Void> desativarFuncionario(
            @PathVariable Long id) {

        funcionarioService.desativarFuncionario(id);

        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<FuncionarioResponse>> listar() {

        List<FuncionarioResponse> response = funcionarioService.listar();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/setor/{setorId}")
    public ResponseEntity<List<FuncionarioResponse>> listarPorSetor(@PathVariable Long setorId) {

        List<FuncionarioResponse> response =
                funcionarioService.listarPorSetor(setorId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/buscar")
    public ResponseEntity<List<FuncionarioResponse>> buscarPorNome(
            @RequestParam String nome) {

        List<FuncionarioResponse> response =
                funcionarioService.buscarPorNome(nome);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/setores")
    public ResponseEntity<List<SetorResponse>> buscarSetores() {
        List<SetorResponse> response = funcionarioService.buscarSetores();

        return ResponseEntity.ok(response);
    }
}