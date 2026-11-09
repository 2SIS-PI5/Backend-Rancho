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

@RestController
@RequestMapping("/pagamento")
@RequiredArgsConstructor
public class PagamentoController {

    private final PagamentoService pagamentoService;

    @PostMapping("/gerar")
    public ResponseEntity<Map<String, Object>> gerarPagamentos() {

        Map<String, Object> resposta = pagamentoService.gerarPagamentos();

        return ResponseEntity.ok(resposta);
    }

    @GetMapping
    public ResponseEntity<List<PagamentoResponse>> listarTodos(@RequestParam(required = false) String setor) {

        List<PagamentoResponse> pagamentos = pagamentoService.listarTodos(setor);

        return ResponseEntity.ok(pagamentos);
    }

    @GetMapping("/pendentes")
    public ResponseEntity<List<PagamentoResponse>> listarPendentes(
            @RequestParam(required = false) String setor) {

        List<PagamentoResponse> pagamentos = pagamentoService.listarPendentes(setor);

        return ResponseEntity.ok(pagamentos);
    }


    @GetMapping("/pagos")
    public ResponseEntity<List<PagamentoResponse>> listarPagos(
            @RequestParam(required = false) String setor) {

        List<PagamentoResponse> pagamentos = pagamentoService.listarPagos(setor);

        return ResponseEntity.ok(pagamentos);
    }


    @GetMapping("/resumo")
    public ResponseEntity<PagamentoResumoResponse> resumoPeriodo() {

        PagamentoResumoResponse response = pagamentoService.resumoPeriodo();

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/pagar")
    public ResponseEntity<PagamentoResponse> pagar(@PathVariable Long id,
            @RequestBody @Valid PagamentoRequest request) {

        PagamentoResponse response = pagamentoService.pagar(id, request.getFormaPagamento());

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/desfazer")
    public ResponseEntity<PagamentoResponse> desfazer(@PathVariable Long id) {

        PagamentoResponse response = pagamentoService.desfazer(id);

        return ResponseEntity.ok(response);
    }
}