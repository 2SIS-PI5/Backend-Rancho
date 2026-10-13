package sptech.school.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class VisaoGeralCustoSetorPeriodoResponse {

    private String periodo;
    private LocalDate dataInicio;
    private LocalDate dataFim;

    private BigDecimal custoCozinha;
    private BigDecimal custoSalao;
    private BigDecimal custoAtividades;
}