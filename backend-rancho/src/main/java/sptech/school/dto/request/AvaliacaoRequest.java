package sptech.school.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AvaliacaoRequest {
    @NotNull
    private Integer nota;

    @NotBlank
    private String descricao;
}
