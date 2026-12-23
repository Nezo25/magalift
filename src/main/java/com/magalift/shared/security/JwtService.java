package com.magalift.shared.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(JwtProperties properties) {
        this.signingKey = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.expirationMs = properties.expirationMs();
    }

    public String gerarToken(UsuarioPrincipal principal) {
        Instant agora = Instant.now();
        Instant expiracao = agora.plusMillis(expirationMs);

        return Jwts.builder()
                .subject(principal.getMatricula())
                .claim("uid", principal.getId())
                .claim("role", principal.getRole().name())
                .claim("nome", principal.getNome())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(expiracao))
                .signWith(signingKey)
                .compact();
    }

    public long getExpirationSeconds() {
        return expirationMs / 1000L;
    }

    public Optional<String> extrairMatriculaValida(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.ofNullable(claims.getSubject())
                    .filter(sub -> !sub.isBlank());
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
