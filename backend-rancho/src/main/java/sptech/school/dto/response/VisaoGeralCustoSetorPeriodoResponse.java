package sptech.school.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Getter
@AllArgsConstructor
public class VisaoGeralCustoSetorPeriodoResponse {

    private String periodo;
    private LocalDate dataInicio;
    private LocalDate dataFim;

    private BigDecimal custoCozinha;
    private BigDecimal custoSalao;
    private BigDecimal custoAtividades;
    private Map<String, BigDecimal> custosPorSetor;

    public VisaoGeralCustoSetorPeriodoResponse(String periodo, LocalDate dataInicio,
            LocalDate dataFim, Map<String, BigDecimal> custosPorSetor) {
        this.periodo = periodo;
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
        this.custosPorSetor = custosPorSetor;
        this.custoCozinha = custosPorSetor.getOrDefault("Cozinha", BigDecimal.ZERO);
        this.custoSalao = custosPorSetor.getOrDefault("Salão", BigDecimal.ZERO);
        this.custoAtividades = custosPorSetor.getOrDefault("Atividades", BigDecimal.ZERO);
    }
}