package sptech.school.dto.request;

import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UsuarioAtualizacaoRequest {

    private String senha;

    @Pattern(regexp = "GESTOR|ADMIN")
    private String role;
}
