package sptech.school.controller;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sptech.school.dto.request.PagamentoRequest;
import sptech.school.dto.response.PagamentoResponse;
import sptech.school.dto.response.PagamentoResumoResponse;
import sptech.school.entity.Pagamento;
import sptech.school.service.PagamentoService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;

@RestController
@RequestMapping("/pagamento")
@RequiredArgsConstructor
public class PagamentoController {

    private final PagamentoService pagamentoService;

    @PostMapping("/gerar")
    public ResponseEntity<Map<String, Object>> gerarPagamentos(
            @RequestParam(required = false) LocalDate inicio) {
        return ResponseEntity.ok(pagamentoService.gerarPagamentos(inicio));
    }

    @GetMapping
    public ResponseEntity<List<PagamentoResponse>> listarTodos(
            @RequestParam(required = false) String setor,
            @RequestParam(required = false) LocalDate inicio) {

        List<PagamentoResponse> pagamentos = pagamentoService.listarTodos(setor, inicio);

        return ResponseEntity.ok(pagamentos);
    }


    @GetMapping("/pendentes")
    public ResponseEntity<List<PagamentoResponse>> listarPendentes(
            @RequestParam(required = false) String setor,
            @RequestParam(required = false) LocalDate inicio) {

        List<PagamentoResponse> pagamentos = pagamentoService.listarPendentes(setor, inicio);

        return ResponseEntity.ok(pagamentos);
    }


    @GetMapping("/pagos")
    public ResponseEntity<List<PagamentoResponse>> listarPagos(
            @RequestParam(required = false) String setor,
            @RequestParam(required = false) LocalDate inicio) {

        List<PagamentoResponse> pagamentos = pagamentoService.listarPagos(setor, inicio);

        return ResponseEntity.ok(pagamentos);
    }


    @GetMapping("/resumo")
    public ResponseEntity<PagamentoResumoResponse> resumoPeriodo(
            @RequestParam(required = false) LocalDate inicio) {

        PagamentoResumoResponse response = pagamentoService.resumoPeriodo(inicio);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/pagar")
    public ResponseEntity<PagamentoResponse> pagar(@PathVariable Long id,
            @RequestBody @Valid PagamentoRequest request) {

        PagamentoResponse response = pagamentoService.pagar(id, request.getFormaPagamento());

        return ResponseEntity.ok(response);
    }
}