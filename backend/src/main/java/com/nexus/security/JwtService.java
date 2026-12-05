package com.nexus.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    public static final int MIN_SECRET_BYTES = 32;

    private final JwtProperties properties;
    private final SecretKey signingKey;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.signingKey = buildSigningKey(properties.secret());
    }

    private static SecretKey buildSigningKey(String secret) {
        if (secret == null || secret.isBlank()) {
            return null;
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_BYTES) {
            log.warn("JWT_SECRET is shorter than {} bytes; JWT signing/validation is disabled", MIN_SECRET_BYTES);
            return null;
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public boolean isConfigured() {
        return signingKey != null;
    }

    public long getAccessTokenExpirationSeconds() {
        return properties.accessTokenExpiration().toSeconds();
    }

    public Duration getRefreshTokenExpiration() {
        return properties.refreshTokenExpiration();
    }

    public String generateAccessToken(NexusUserPrincipal principal) {
        if (signingKey == null) {
            throw new IllegalStateException("JWT_SECRET is not configured with at least " + MIN_SECRET_BYTES + " bytes");
        }
        Instant now = Instant.now();
        Instant expiry = now.plus(properties.accessTokenExpiration());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(properties.issuer())
                .subject(principal.getUserId().toString())
                .claim("email", principal.getEmail())
                .claim("role", principal.getPlatformRole())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }

    public Optional<NexusUserPrincipal> parseAndValidate(String token) {
        if (signingKey == null || token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(properties.issuer())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            UUID userId = UUID.fromString(claims.getSubject());
            String email = claims.get("email", String.class);
            String role = claims.get("role", String.class);
            return Optional.of(new NexusUserPrincipal(userId, email, "", role, true));
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("Invalid or expired JWT token: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
