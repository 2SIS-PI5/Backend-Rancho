package sptech.school.dto.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AvaliacaoResponse {
    private Long funcionarioId;
    private String nome;
    private Integer nota;
    private String descricao;
    private String avaliadorNome;
}
