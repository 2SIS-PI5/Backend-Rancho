package sptech.school.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class VisaoGeralCustoSetorResponse {

    private String setor;
    private BigDecimal custoTotal;
    private BigDecimal porcentagem;
    private Long qtdFuncionarios;
}