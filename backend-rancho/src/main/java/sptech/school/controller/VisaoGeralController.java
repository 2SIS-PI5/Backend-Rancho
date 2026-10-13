package sptech.school.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import sptech.school.dto.response.VisaoGeralCustoPeriodoResponse;
import sptech.school.dto.response.VisaoGeralCustoSetorPeriodoResponse;
import sptech.school.dto.response.VisaoGeralCustoSetorResponse;
import sptech.school.dto.response.VisaoGeralKpiResponse;
import sptech.school.entity.enums.PeriodoVisaoGeral;
import sptech.school.service.VisaoGeralService;

import java.util.List;

@RestController
@RequestMapping("/visao-geral")
@RequiredArgsConstructor
public class VisaoGeralController {

    private final VisaoGeralService service;

    @GetMapping("/kpis")
    public ResponseEntity<VisaoGeralKpiResponse> buscarKpis(@RequestParam PeriodoVisaoGeral periodo) {
        return ResponseEntity.ok(service.buscarKpis(periodo));
    }

    @GetMapping("/custos-periodo")
    public ResponseEntity<List<VisaoGeralCustoPeriodoResponse>> buscarCustosPorPeriodo(
            @RequestParam PeriodoVisaoGeral periodo) {

        List<VisaoGeralCustoPeriodoResponse> resposta = service.buscarCustosPorPeriodo(periodo);

        return ResponseEntity.ok(resposta);
    }

    @GetMapping("/custos-setor")
    public ResponseEntity<List<VisaoGeralCustoSetorResponse>> buscarCustosPorSetor(
            @RequestParam PeriodoVisaoGeral periodo) {
        return ResponseEntity.ok(service.buscarCustosPorSetor(periodo));
    }

    @GetMapping("/evolucao-custos-setor")
    public ResponseEntity<List<VisaoGeralCustoSetorPeriodoResponse>> buscarEvolucaoCustosPorSetor(
            @RequestParam PeriodoVisaoGeral periodo
    ) {
        return ResponseEntity.ok(
                service.buscarEvolucaoCustosPorSetor(periodo)
        );
    }
}