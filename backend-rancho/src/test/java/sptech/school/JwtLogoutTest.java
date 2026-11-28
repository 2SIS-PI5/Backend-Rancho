package sptech.school;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import sptech.school.entity.Usuario;
import sptech.school.repository.UsuarioRepository;
import sptech.school.security.JwtAuthenticationFilter;
import sptech.school.security.JwtService;
import sptech.school.service.LoginService;

import java.util.Date;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtLogoutTest {

    private static final String SECRET = "rancho-test-jwt-signing-key-012345";

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void logoutInvokesAtomicTokenVersionIncrement() {
        UsuarioRepository repository = mock(UsuarioRepository.class);
        Usuario usuario = usuario(0);
        when(repository.findById(1L)).thenReturn(Optional.of(usuario));
        when(repository.incrementTokenVersion(1L)).thenReturn(1);
        LoginService service = new LoginService(repository, mock(PasswordEncoder.class),
                new JwtService(SECRET, 60_000));

        service.logout(1L);

        verify(repository).incrementTokenVersion(1L);
        verify(repository, never()).save(usuario);
    }

    @Test
    void logoutRejectsWhenAtomicIncrementUpdatesNoRow() {
        UsuarioRepository repository = mock(UsuarioRepository.class);
        when(repository.findById(1L)).thenReturn(Optional.of(usuario(0)));
        when(repository.incrementTokenVersion(1L)).thenReturn(0);
        LoginService service = new LoginService(repository, mock(PasswordEncoder.class),
                new JwtService(SECRET, 60_000));

        assertThrows(IllegalStateException.class, () -> service.logout(1L));
    }

    @Test
    void rejectsPreviouslyIssuedTokenAfterLogoutVersionChanges() throws Exception {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        String oldToken = jwtService.generateToken(usuario(0));
        UsuarioRepository repository = mock(UsuarioRepository.class);
        when(repository.findById(1L)).thenReturn(Optional.of(usuario(1)));
        MockHttpServletResponse response = authenticate(jwtService, repository, oldToken);

        assertEquals(401, response.getStatus());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void acceptsTokenWhenItsVersionMatchesThePersistedUserVersion() throws Exception {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        String token = jwtService.generateToken(usuario(2));
        UsuarioRepository repository = mock(UsuarioRepository.class);
        when(repository.findById(1L)).thenReturn(Optional.of(usuario(2)));

        MockHttpServletResponse response = authenticate(jwtService, repository, token);

        assertEquals(200, response.getStatus());
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void acceptsMissingVersionOnlyForLegacyTokenAtDatabaseVersionZero() throws Exception {
        assertClaimBehavior(null, true, 0);
        assertClaimBehavior(null, false, 1);
    }

    @Test
    void rejectsNullNegativeMalformedAndUnexpectedTokenVersions() throws Exception {
        assertClaimBehavior(null, false, 0, true, 0);
        assertClaimBehavior(-1, false, 0);
        assertClaimBehavior("1", false, 0);
        assertClaimBehavior(true, false, 0);
        assertClaimBehavior(2147483648L, false, 0);
    }

    @Test
    void rejectsExpiredAndMalformedTokensWithUnauthorized() throws Exception {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        String expired = Jwts.builder()
                .setSubject("1")
                .claim("role", "GESTOR")
                .claim("tokenVersion", 0)
                .setIssuedAt(new Date(System.currentTimeMillis() - 120_000))
                .setExpiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes()), SignatureAlgorithm.HS256)
                .compact();

        UsuarioRepository repository = mock(UsuarioRepository.class);
        MockHttpServletResponse response = authenticate(jwtService, repository, expired);

        assertEquals(401, response.getStatus());
        verify(repository, never()).findById(any());

        response = authenticate(jwtService, repository, "not-a-jwt");
        assertEquals(401, response.getStatus());
    }

    @Test
    void databaseLookupFailureReturns503AndDoesNotAuthenticate() throws Exception {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        String token = jwtService.generateToken(usuario(0));
        UsuarioRepository repository = mock(UsuarioRepository.class);
        when(repository.findById(1L)).thenThrow(new CannotAcquireLockException("database unavailable"));

        MockHttpServletResponse response = authenticate(jwtService, repository, token);

        assertEquals(503, response.getStatus());
        assertFalse(response.getContentAsString().contains("database unavailable"));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private void assertClaimBehavior(Object rawVersion, boolean missing, int databaseVersion) throws Exception {
        assertClaimBehavior(rawVersion, missing, databaseVersion, false, databaseVersion);
    }

    private void assertClaimBehavior(Object rawVersion, boolean missing, int databaseVersion,
                                     boolean presentAsNull, int ignoredDatabaseVersion) throws Exception {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        UsuarioRepository repository = mock(UsuarioRepository.class);
        when(repository.findById(1L)).thenReturn(Optional.of(usuario(databaseVersion)));

        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn("1");
        when(claims.get("role")).thenReturn("GESTOR");
        when(claims.containsKey("tokenVersion")).thenReturn(!missing);
        if (!missing) {
            when(claims.get("tokenVersion")).thenReturn(presentAsNull ? null : rawVersion);
        }

        @SuppressWarnings("unchecked")
        Jws<Claims> jws = mock(Jws.class);
        when(jws.getBody()).thenReturn(claims);
        JwtService mockedJwtService = mock(JwtService.class);
        when(mockedJwtService.parse("test-token")).thenReturn(jws);

        MockHttpServletResponse response = authenticate(mockedJwtService, repository, "test-token");

        if (missing && databaseVersion == 0) {
            assertEquals(200, response.getStatus());
            assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        } else {
            assertEquals(401, response.getStatus());
            assertNull(SecurityContextHolder.getContext().getAuthentication());
        }
    }

    private MockHttpServletResponse authenticate(JwtService jwtService,
                                                  UsuarioRepository repository,
                                                  String token) throws Exception {
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService, repository);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest request,
                                 jakarta.servlet.ServletResponse response) {
                if (((MockHttpServletResponse) response).getStatus() == 200) {
                    // Successful filter chains remain at MockFilterChain's default status.
                }
            }
        };
        filter.doFilter(request, response, chain);
        if (response.getStatus() == 200 && SecurityContextHolder.getContext().getAuthentication() != null) {
            return response;
        }
        return response;
    }

    private Usuario usuario(int tokenVersion) {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Synthetic manager");
        usuario.setEmail("manager@example.com");
        usuario.setRole("GESTOR");
        usuario.setTokenVersion(tokenVersion);
        return usuario;
    }
}
