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
    private List<HistoricoDataResponse> datas;
    private BigDecimal valorDiaria;
    private BigDecimal valorPrevisto;
    private BigDecimal valorPago;
    private String formaPagamento;
    private String statusPagamento;

    public HistoricoFuncionarioResponse(Long funcionarioId, String nome, String setor,
            Integer diasTrabalhados, BigDecimal valorTotal,
            List<HistoricoPagamentoResponse> pagamentos) {
        this.funcionarioId = funcionarioId;
        this.nome = nome;
        this.setor = setor;
        this.diasTrabalhados = diasTrabalhados;
        this.valorTotal = valorTotal;
        this.pagamentos = pagamentos;
    }
}
