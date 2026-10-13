package sptech.school.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import sptech.school.entity.enums.FormaPagamento;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class HistoricoPagamentoResponse {

    private BigDecimal valor;
    private FormaPagamento formaPagamento;
}