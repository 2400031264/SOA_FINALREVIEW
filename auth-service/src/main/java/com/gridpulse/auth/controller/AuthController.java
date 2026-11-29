package com.gridpulse.auth.controller;

import com.gridpulse.auth.dto.*;
import com.gridpulse.auth.model.Role;
import com.gridpulse.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Public self-registration (always creates a USER). */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req, Role.USER);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    /** ADMIN only: create another admin / facility manager account. */
    @PostMapping("/users/admin")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse registerAdmin(@Valid @RequestBody RegisterRequest req) {
        return authService.register(req, Role.ADMIN);
    }

    /** ADMIN only. */
    @GetMapping("/users")
    public List<UserResponse> users() {
        return authService.listUsers();
    }

    /** Any authenticated caller: confirms the token is valid and returns identity. */
    @GetMapping("/validate")
    public Map<String, Object> validate(Authentication auth) {
        return Map.of("valid", true, "username", auth.getName(),
                "authorities", auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
    }
}
