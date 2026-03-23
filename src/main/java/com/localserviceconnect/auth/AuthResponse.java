package com.localserviceconnect.auth;

public record AuthResponse(
        String token,
        Long userId,
        String name,
        String email,
        String role
) {
}
