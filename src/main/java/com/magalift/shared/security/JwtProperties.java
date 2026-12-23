package com.magalift.shared.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;

@ConfigurationProperties(prefix = "magalift.security.jwt")
public record JwtProperties(
        String secret,
        long expirationMs
) {
    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("magalift.security.jwt.secret deve ter pelo menos 32 bytes (256 bits).");
        }
        if (expirationMs <= 0) {
            throw new IllegalArgumentException("magalift.security.jwt.expiration-ms deve ser maior que zero.");
        }
    }
}
