package sptech.school.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import sptech.school.dto.request.UsuarioAtualizacaoRequest;
import sptech.school.dto.request.UsuarioRequest;
import sptech.school.dto.response.UsuarioResumoResponse;
import sptech.school.entity.Usuario;
import sptech.school.repository.UsuarioRepository;
import sptech.school.security.AuthenticatedUser;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioResumoResponse criar(UsuarioRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication.getPrincipal() instanceof AuthenticatedUser principal)
                || !"GESTOR".equals(principal.getRole())) {
            throw new AccessDeniedException("Apenas GESTOR pode criar usuários.");
        }

        if (usuarioRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email já existe.");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(request.getNome());
        usuario.setEmail(request.getEmail());
        usuario.setSenha(passwordEncoder.encode(request.getSenha()));
        usuario.setRole(request.getRole());
        return UsuarioResumoResponse.from(usuarioRepository.save(usuario));
    }


    public UsuarioResumoResponse atualizar(
            Long id,
            UsuarioAtualizacaoRequest request
    ) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication.getPrincipal() instanceof AuthenticatedUser principal)
                || !"GESTOR".equals(principal.getRole())) {
            throw new AccessDeniedException("Apenas GESTOR pode atualizar usuários.");
        }

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado."));

        if (request.getRole() != null) {
            usuario.setRole(request.getRole());
        }

        if (request.getSenha() != null && !request.getSenha().isBlank()) {
            usuario.setSenha(passwordEncoder.encode(request.getSenha()));
        }

        return UsuarioResumoResponse.from(usuarioRepository.save(usuario));
    }


    public java.util.List<UsuarioResumoResponse> listar() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication.getPrincipal() instanceof AuthenticatedUser principal)
                || !"GESTOR".equals(principal.getRole())) {
            throw new AccessDeniedException("Apenas GESTOR pode listar usuários.");
        }

        return usuarioRepository.findAll()
                .stream()
                .map(UsuarioResumoResponse::from)
                .toList();
    }
}
