package sptech.school.dto.response;

import lombok.Getter;
import lombok.Setter;
import sptech.school.entity.enums.StatusFuncionario;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class FuncionarioResponse {

    private Long id;
    private String nome;
    private String telefone;
    private String email;
    private String cep;
    private String chavePix;
    private String setor;
    private Long setorId;
    private BigDecimal valorDiaria;
    private Boolean ajudaTransporte;
    private StatusFuncionario status;
    private LocalDateTime criadoEm;
    private Double mediaAvaliacao;
    private Long quantidadeAvaliacoes;
}