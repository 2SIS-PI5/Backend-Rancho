package sptech.school.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class HistoricoResumoResponse {

    private BigDecimal custoTotalMaoObra;
    private BigDecimal pagoDinheiro;
    private BigDecimal pagoPix;
    private Long quantidadeFuncionarios;
}
