package sptech.school.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
public class HistoricoResumoResponse {

    private BigDecimal custoTotalMaoObra;
    private BigDecimal pagoDinheiro;
    private BigDecimal pagoPix;
    private Long quantidadeFuncionarios;
    private BigDecimal totalPrevisto;
    private BigDecimal totalPago;
    private BigDecimal totalPendente;
    private Long quantidadePagos;
    private Long quantidadePendentes;

    public HistoricoResumoResponse(BigDecimal custoTotalMaoObra, BigDecimal pagoDinheiro,
            BigDecimal pagoPix, Long quantidadeFuncionarios) {
        this.custoTotalMaoObra = custoTotalMaoObra;
        this.pagoDinheiro = pagoDinheiro;
        this.pagoPix = pagoPix;
        this.quantidadeFuncionarios = quantidadeFuncionarios;
    }
}
