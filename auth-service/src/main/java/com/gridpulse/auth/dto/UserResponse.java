package com.gridpulse.auth.dto;

import com.gridpulse.auth.model.User;

public record UserResponse(Long id, String username, String email, String role) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getRole().name());
    }
}
