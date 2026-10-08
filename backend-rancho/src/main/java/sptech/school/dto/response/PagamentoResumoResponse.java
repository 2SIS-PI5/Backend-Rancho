package sptech.school.dto.response;

import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class PagamentoResumoResponse {

    private LocalDate inicio;
    private LocalDate fim;
    private BigDecimal totalPagoDinheiro;
    private BigDecimal totalPagoPix;
    private BigDecimal custoTotalMO;
}