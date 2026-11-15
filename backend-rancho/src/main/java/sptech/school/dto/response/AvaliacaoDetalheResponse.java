package sptech.school.dto.response;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
public class AvaliacaoDetalheResponse {
    private Long id;
    private Integer nota;
    private String descricao;
    private LocalDateTime criadoEm;
    private String avaliadorNome;
}
