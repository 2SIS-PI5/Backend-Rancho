package sptech.school.dto.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AvaliacaoFuncionarioResponse {

    private Long funcionarioId;
    private String nome;
    private String cargo;
    private Double mediaAvaliacoes;
    private Long quantidadeAvaliacoes;
}
