package sptech.school.dto.response;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
public class AvaliacoesDetalheResponse {
    private ResumoAvaliacoesResponse resumo;
    private List<AvaliacaoDetalheResponse> avaliacoes;
}
