package com.loanflow.auth.dto;

public record AuthResponse(
        String accessToken,
        long expiresIn,
        String role
) {}
