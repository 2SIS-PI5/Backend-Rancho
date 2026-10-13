package sptech.school.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import sptech.school.dto.request.LoginRequest;
import sptech.school.dto.response.LoginResponse;
import sptech.school.entity.Usuario;
import sptech.school.repository.UsuarioRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoginService {

    private final UsuarioRepository usuarioRepository;

    public LoginResponse login(LoginRequest request) {

        log.info("Iniciando tentativa de login para o email: {}", request.getEmail());

        Usuario usuario = usuarioRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.warn("Login falhou: usuário não encontrado para o email: {}", request.getEmail());
                    return new RuntimeException("Email ou senha inválidos");
                });

        log.info("Usuário encontrado: {} - Role: {}", usuario.getNome(), usuario.getRole());

        if (!usuario.getSenha().equals(request.getSenha())) {
            log.warn("Login falhou: senha inválida para o email: {}", request.getEmail());
            throw new RuntimeException("Email ou senha inválidos");
        }

        log.info("Login realizado com sucesso para o usuário: {}", usuario.getNome());

        return new LoginResponse("login-realizado");
    }
}