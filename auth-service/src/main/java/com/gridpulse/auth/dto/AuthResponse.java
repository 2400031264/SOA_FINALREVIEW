package com.gridpulse.auth.dto;

public record AuthResponse(String token, String tokenType, long expiresInMs, Long userId, String username, String role) { }
