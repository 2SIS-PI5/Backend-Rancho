package sptech.school.dto.response;

import lombok.Getter;
import lombok.Setter;
import sptech.school.entity.enums.FormaPagamento;
import sptech.school.entity.enums.StatusPagamento;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class PagamentoResponse {

    private Long id;
    private Long funcionarioId;
    private String funcionarioNome;
    private String setor;
    private String telefone;
    private String chavePix;
    private Integer quantidadeDias;
    private BigDecimal valorDiaria;
    private BigDecimal valorAPagar;
    private FormaPagamento formaPagamento;
    private LocalDate dataPagamento;
    private StatusPagamento status;
    private LocalDate periodoInicio;
}