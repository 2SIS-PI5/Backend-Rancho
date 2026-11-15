package sptech.school.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import sptech.school.entity.Usuario;

@Getter
@AllArgsConstructor
public class UsuarioResumoResponse {

    private Long id;
    private String nome;
    private String email;
    private String role;

    public static UsuarioResumoResponse from(Usuario usuario) {
        return new UsuarioResumoResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getRole()
        );
    }
}
