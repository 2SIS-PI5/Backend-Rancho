package sptech.school.dto.request;

import lombok.Getter;
import lombok.Setter;
import jakarta.validation.constraints.NotNull;
import sptech.school.entity.enums.FormaPagamento;

@Getter
@Setter
public class PagamentoRequest {

    @NotNull(message = "A forma de pagamento é obrigatória.")
    private FormaPagamento formaPagamento;
}