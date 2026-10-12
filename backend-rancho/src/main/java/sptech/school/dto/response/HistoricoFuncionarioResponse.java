package sptech.school.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
public class HistoricoFuncionarioResponse {
    private Long funcionarioId;
    private String nome;
    private String setor;
    private Integer diasTrabalhados;
    private BigDecimal valorTotal;
    private List<HistoricoPagamentoResponse> pagamentos;
}
