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
    private LocalDate semanaAtualInicio;
    private LocalDate primeiraSemanaInicio;
    private long escalasSemPagamento;
    private OutrasSemanas outrasSemanas = new OutrasSemanas();

    @Getter
    @Setter
    public static class OutrasSemanas {
        private long pendentesQuantidade;
        private BigDecimal pendentesValor = BigDecimal.ZERO;
        private long aGerarQuantidade;
        private LocalDate semanaMaisAntigaInicio;
    }
}