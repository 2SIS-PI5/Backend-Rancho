package sptech.school.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import sptech.school.dto.request.LoginRequest;
import sptech.school.dto.response.LoginResponse;
import sptech.school.dto.response.UsuarioResumoResponse;
import sptech.school.entity.Usuario;
import sptech.school.repository.UsuarioRepository;
import sptech.school.security.JwtService;

@Service
@RequiredArgsConstructor
public class LoginService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public LoginResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Email ou senha inválidos"));

        if (isBcryptHash(usuario.getSenha())) {
            if (!passwordEncoder.matches(request.getSenha(), usuario.getSenha())) {
                throw new BadCredentialsException("Email ou senha inválidos");
            }
        } else {
            if (usuario.getSenha() == null || !usuario.getSenha().equals(request.getSenha())) {
                throw new BadCredentialsException("Email ou senha inválidos");
            }
            usuario.setSenha(passwordEncoder.encode(request.getSenha()));
            usuarioRepository.save(usuario);
        }

        return new LoginResponse(
                jwtService.generateToken(usuario),
                UsuarioResumoResponse.from(usuario));
    }

    @org.springframework.transaction.annotation.Transactional
    public void logout(Long usuarioId) {
        usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalStateException("Usuário autenticado não encontrado."));
        int updated = usuarioRepository.incrementTokenVersion(usuarioId);
        if (updated != 1) {
            throw new IllegalStateException("Não foi possível invalidar a sessão do usuário.");
        }
    }

    private boolean isBcryptHash(String value) {
        return value != null && value.matches("^\\$2[aby]?\\$\\d{2}\\$[./A-Za-z0-9]{53}$");
    }
}