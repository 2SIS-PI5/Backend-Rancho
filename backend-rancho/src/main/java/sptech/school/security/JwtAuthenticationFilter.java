package sptech.school.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import sptech.school.entity.Usuario;
import sptech.school.repository.UsuarioRepository;

import org.springframework.dao.DataAccessException;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7).trim();
            try {
                Claims claims = jwtService.parse(token).getBody();
                String subject = claims.getSubject();
                if (subject == null) {
                    throw new JwtException("JWT subject is required");
                }

                Long userId;
                try {
                    userId = Long.valueOf(subject);
                } catch (NumberFormatException exception) {
                    throw new JwtException("JWT subject is invalid");
                }

                Integer issuedTokenVersion;
                if (!claims.containsKey("tokenVersion")) {
                    // Compatibility: tokens issued before tokenVersion was introduced use version zero.
                    issuedTokenVersion = 0;
                } else {
                    Object rawTokenVersion = claims.get("tokenVersion");
                    if (!(rawTokenVersion instanceof Integer)
                            || (Integer) rawTokenVersion < 0) {
                        throw new JwtException("JWT tokenVersion is invalid");
                    }
                    issuedTokenVersion = (Integer) rawTokenVersion;
                }

                Object roleClaim = claims.get("role");
                if (!(roleClaim instanceof String)) {
                    throw new JwtException("JWT role is invalid");
                }

                Usuario usuario;
                try {
                    usuario = usuarioRepository.findById(userId).orElse(null);
                } catch (DataAccessException exception) {
                    SecurityContextHolder.clearContext();
                    writeServiceUnavailable(response);
                    return;
                }

                if (usuario != null && usuario.getRole() != null
                        && usuario.getRole().equals(roleClaim)
                        && usuario.getTokenVersion() == issuedTokenVersion) {
                    AuthenticatedUser principal = new AuthenticatedUser(
                            usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getRole());
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    principal, null, principal.getAuthorities());
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                    filterChain.doFilter(request, response);
                    return;
                }

                SecurityContextHolder.clearContext();
                writeUnauthorized(response);
                return;
            } catch (JwtException | IllegalArgumentException exception) {
                SecurityContextHolder.clearContext();
                writeUnauthorized(response);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\":\"Autenticação necessária.\"}");
    }

    private void writeServiceUnavailable(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\":\"Serviço de autenticação temporariamente indisponível.\"}");
    }
}
