package sptech.school.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import sptech.school.entity.Usuario;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.regex.Pattern;

@Service
public class JwtService {

    private static final String ALGORITHM = "HS256";
    private static final Pattern HS256_HEADER =
            Pattern.compile("\"alg\"\\s*:\\s*\"" + ALGORITHM + "\"");
    private final SecretKey signingKey;
    private final long expirationMillis;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration}") long expirationMillis) {
        if (secret == null || secret.isBlank() || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET must contain at least 32 bytes");
        }
        if (expirationMillis <= 0) {
            throw new IllegalStateException("JWT_EXPIRATION must be positive");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMillis = expirationMillis;
    }

    public String generateToken(Usuario usuario) {
        Instant issuedAt = Instant.now();
        return Jwts.builder()
                .setSubject(usuario.getId().toString())
                .claim("role", usuario.getRole())
                .claim("tokenVersion", usuario.getTokenVersion())
                .setIssuedAt(Date.from(issuedAt))
                .setExpiration(Date.from(issuedAt.plusMillis(expirationMillis)))
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public Jws<Claims> parse(String token) {
        if (!hasHs256Header(token)) {
            throw new JwtException("Unsupported JWT algorithm");
        }
        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token);
    }

    private boolean hasHs256Header(String token) {
        try {
            String header = token.substring(0, token.indexOf('.'));
            String decodedHeader = new String(
                    java.util.Base64.getUrlDecoder().decode(header),
                    StandardCharsets.UTF_8);
            return HS256_HEADER.matcher(decodedHeader).find();
        } catch (RuntimeException exception) {
            return false;
        }
    }
}
