package com.saas.multitenantplatform.auth.controller;

import com.saas.multitenantplatform.auth.dto.AuthResponse;
import com.saas.multitenantplatform.auth.dto.LoginRequest;
import com.saas.multitenantplatform.auth.dto.RegisterTenantRequest;
import com.saas.multitenantplatform.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterTenantRequest request) {
        return ResponseEntity.ok(authService.registerTenant(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(authService.refreshToken(body.get("refreshToken")));
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, String>> me() {
        // Spring Security puts the authenticated user in the context
        var auth = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication();
        var user = (com.saas.multitenantplatform.user.entity.User) auth.getPrincipal();
        return ResponseEntity.ok(Map.of(
                "userId", user.getId().toString(),
                "email", user.getEmail(),
                "role", user.getRole().name(),
                "tenantId", user.getTenant().getId().toString()
        ));
    }
}