package com.loanflow.common.security;

/**
 * Extracted claims from a validated JWT token.
 */
public record JwtClaims(
        Long userId,
        String email,
        String role
) {}
