package sptech.school.dto.response;

import lombok.Getter;
import lombok.Setter;
import java.util.Map;

@Getter
@Setter
public class ResumoAvaliacoesResponse {
    private Double media;
    private Long total;
    private Map<Integer, Long> porNota;
    private Long comComentarios;
}
