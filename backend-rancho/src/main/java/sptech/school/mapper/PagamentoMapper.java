package sptech.school.mapper;

import org.springframework.stereotype.Component;
import sptech.school.dto.response.PagamentoResponse;
import sptech.school.dto.response.PagamentoResumoResponse;
import sptech.school.entity.Pagamento;

import java.math.BigDecimal;
import java.util.List;

@Component
public class PagamentoMapper {

    public PagamentoResponse toResponse(Pagamento pagamento) {

        PagamentoResponse response = new PagamentoResponse();

        response.setId(pagamento.getId());
        response.setFuncionarioId(pagamento.getFuncionario().getId());
        response.setFuncionarioNome(pagamento.getFuncionario().getNome());
        response.setSetor(pagamento.getFuncionario().getSetor().getNome());
        response.setTelefone(pagamento.getFuncionario().getTelefone());
        response.setChavePix(pagamento.getFuncionario().getChavePix());
        response.setQuantidadeDias(pagamento.getEscalas().size());
        response.setValorDiaria(pagamento.getFuncionario().getValorDiaria());
        response.setValorAPagar(pagamento.getValor());
        response.setFormaPagamento(pagamento.getFormaPagamento());
        response.setDataPagamento(pagamento.getDataPagamento());
        response.setStatus(pagamento.getStatus());
        response.setPeriodoInicio(pagamento.getPeriodoInicio());

        return response;
    }

    public List<PagamentoResponse> toResponseList(List<Pagamento> pagamentos) {

        return pagamentos.stream().map(this::toResponse).toList();
    }

    public PagamentoResumoResponse toResumoResponse(BigDecimal totalPagoPix, BigDecimal totalPagoDinheiro,
            BigDecimal custoTotalMO, Pagamento ultimoPagamento) {

        PagamentoResumoResponse response = new PagamentoResumoResponse();

        response.setTotalPagoPix(totalPagoPix);
        response.setTotalPagoDinheiro(totalPagoDinheiro);
        response.setCustoTotalMO(custoTotalMO);

        if (ultimoPagamento != null) {
            response.setInicio(ultimoPagamento.getPeriodoInicio());
            response.setFim(ultimoPagamento.getPeriodoFim());
        }

        return response;
    }
}