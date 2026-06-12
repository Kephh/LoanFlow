package com.loanflow.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Shared JWT utility for token generation and validation.
 *
 * Every microservice uses this to validate incoming tokens.
 * Only auth-service uses the generation methods.
 */
public class JwtUtil {

    private final SecretKey signingKey;
    private final long expirationMs;

    /**
     * @param secret       HMAC-SHA256 secret (min 32 chars). Injected via JWT_SECRET env var.
     * @param expirationMs Token TTL in milliseconds (e.g., 3600000 for 1 hour).
     */
    public JwtUtil(String secret, long expirationMs) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    /**
     * Issues a signed JWT with the given claims.
     * Used exclusively by auth-service.
     */
    public String generateToken(Long userId, String email, String role) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("email", email)
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    /**
     * Parses and validates a token. Throws JwtException if invalid or expired.
     */
    public JwtClaims validateToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return new JwtClaims(
                Long.parseLong(claims.getSubject()),
                claims.get("email", String.class),
                claims.get("role", String.class)
        );
    }

    /**
     * Checks if a token is valid without throwing.
     */
    public boolean isTokenValid(String token) {
        try {
            validateToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
