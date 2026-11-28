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
        response.setChavePix(pagamento.getFuncionario().getChavePix());
        // quantidadeDias should reflect distinct calendar dates paid, not number of PagamentoEscala links.
        int quantidadeLinks = pagamento.getEscalas() == null ? 0 : pagamento.getEscalas().size();
        // compute distinct paid dates from escalas
        long quantidadeDiasDistinct = 0;
        if (pagamento.getEscalas() != null && !pagamento.getEscalas().isEmpty()) {
            quantidadeDiasDistinct = pagamento.getEscalas().stream()
                    .map(pe -> pe.getEscalaFuncionario().getEscala().getDataEscala())
                    .distinct()
                    .count();
        }
        // Use distinct calendar dates when available; fall back to link count only if distinct count is zero.
        int quantidadeDias = (int) (quantidadeDiasDistinct > 0 ? quantidadeDiasDistinct : quantidadeLinks);
        response.setQuantidadeDias(quantidadeDias);
        // Use the persisted payment value per distinct paid date when available.
        if (pagamento.getValor() != null && quantidadeDias > 0) {
            BigDecimal diariaCalculada = pagamento.getValor()
                    .divide(BigDecimal.valueOf(quantidadeDias), 2, java.math.RoundingMode.HALF_UP);
            response.setValorDiaria(diariaCalculada);
        } else {
            response.setValorDiaria(pagamento.getFuncionario().getValorDiaria());
        }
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
