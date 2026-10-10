package sptech.school.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AvaliacaoRequest {
    @NotNull
    @Min(1)
    @Max(5)
    private Integer nota;

    @NotBlank
    @Size(max = 255)
    private String descricao;
}
