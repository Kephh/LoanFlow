package com.loanflow.common.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private final String secret = "v9y$B&E)H@McQfTjWnZr4u7x!A%C*F-JaNdRgUkXp2s5v8y/B?E(G+KbPeShVmYq"; // 512-bit secure secret
    private final long expirationMs = 3600000; // 1 hour

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(secret, expirationMs);
    }

    @Test
    void testGenerateAndValidateToken_Success() {
        Long userId = 123L;
        String email = "borrower@example.com";
        String role = "BORROWER";

        String token = jwtUtil.generateToken(userId, email, role);
        assertNotNull(token);
        assertFalse(token.isEmpty());

        JwtClaims claims = jwtUtil.validateToken(token);
        assertEquals(userId, claims.userId());
        assertEquals(email, claims.email());
        assertEquals(role, claims.role());
    }

    @Test
    void testIsTokenValid_Success() {
        String token = jwtUtil.generateToken(123L, "borrower@example.com", "BORROWER");
        assertTrue(jwtUtil.isTokenValid(token));
    }

    @Test
    void testIsTokenValid_InvalidSignature() {
        String token = jwtUtil.generateToken(123L, "borrower@example.com", "BORROWER");
        String invalidToken = token + "corrupted";
        assertFalse(jwtUtil.isTokenValid(invalidToken));
        assertThrows(JwtException.class, () -> jwtUtil.validateToken(invalidToken));
    }

    @Test
    void testValidateToken_Expired() throws InterruptedException {
        // Create a JwtUtil with tiny expiration
        JwtUtil shortLivedJwtUtil = new JwtUtil(secret, 1); // 1 ms expiration
        String token = shortLivedJwtUtil.generateToken(123L, "borrower@example.com", "BORROWER");
        
        // Wait briefly to ensure expiration
        Thread.sleep(10);
        
        assertFalse(shortLivedJwtUtil.isTokenValid(token));
        assertThrows(JwtException.class, () -> shortLivedJwtUtil.validateToken(token));
    }

    @Test
    void testValidateToken_NullOrEmpty() {
        assertFalse(jwtUtil.isTokenValid(null));
        assertFalse(jwtUtil.isTokenValid(""));
        assertThrows(IllegalArgumentException.class, () -> jwtUtil.validateToken(null));
        assertThrows(IllegalArgumentException.class, () -> jwtUtil.validateToken(""));
    }
}
