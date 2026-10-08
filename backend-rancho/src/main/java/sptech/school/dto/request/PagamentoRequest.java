package sptech.school.dto.request;

import lombok.Getter;
import lombok.Setter;
import sptech.school.entity.enums.FormaPagamento;

@Getter
@Setter
public class PagamentoRequest {

    private FormaPagamento formaPagamento;
}