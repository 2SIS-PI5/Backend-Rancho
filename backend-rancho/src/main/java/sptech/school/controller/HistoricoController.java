package sptech.school.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sptech.school.dto.response.HistoricoDetalhePeriodoResponse;
import sptech.school.dto.response.HistoricoFuncionarioResponse;
import sptech.school.dto.response.HistoricoResumoResponse;
import sptech.school.service.HistoricoService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/historico")
@RequiredArgsConstructor
public class HistoricoController {

    private final HistoricoService historicoService;

    @GetMapping("/resumo")
    public ResponseEntity<HistoricoResumoResponse> buscarResumo(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {

        HistoricoResumoResponse response =
                historicoService.buscarResumo(inicio, fim);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/funcionariosPagamentos")
    public List<HistoricoFuncionarioResponse> buscarFuncionarios(@RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate inicio,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fim
    ) {

        return historicoService.buscarFuncionarios(inicio, fim);
    }

    @GetMapping("/detalhesPeriodo")
    public ResponseEntity<List<HistoricoDetalhePeriodoResponse>> buscarDetalhesPeriodo(
            @RequestParam LocalDate inicio, @RequestParam LocalDate fim) {

        return ResponseEntity.ok(historicoService.buscarDetalhesPeriodo(inicio, fim));
    }

}
