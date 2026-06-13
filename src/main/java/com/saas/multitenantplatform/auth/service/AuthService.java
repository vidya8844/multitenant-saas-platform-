package com.saas.multitenantplatform.auth.service;

import com.saas.multitenantplatform.auth.dto.AuthResponse;
import com.saas.multitenantplatform.auth.dto.LoginRequest;
import com.saas.multitenantplatform.auth.dto.RegisterTenantRequest;
import com.saas.multitenantplatform.security.JwtService;
import com.saas.multitenantplatform.tenant.Tenant;
import com.saas.multitenantplatform.tenant.TenantRepository;
import com.saas.multitenantplatform.user.entity.RefreshToken;
import com.saas.multitenantplatform.user.entity.User;
import com.saas.multitenantplatform.user.repository.RefreshTokenRepository;
import com.saas.multitenantplatform.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${app.jwt.refresh-expiration-ms}")
    private long refreshExpirationMs;

    @Transactional
    public AuthResponse registerTenant(RegisterTenantRequest request) {
        // Check slug uniqueness
        if (tenantRepository.existsBySlug(request.getSlug())) {
            throw new RuntimeException("Slug '" + request.getSlug() + "' is already taken");
        }

        // Create tenant
        Tenant tenant = Tenant.builder()
                .name(request.getCompanyName())
                .slug(request.getSlug())
                .schemaName(request.getSlug())
                .plan(Tenant.Plan.FREE)
                .active(true)
                .build();
        tenant = tenantRepository.save(tenant);

        // Create super admin user for this tenant
        User admin = User.builder()
                .tenant(tenant)
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(User.Role.SUPER_ADMIN)
                .active(true)
                .build();
        admin = userRepository.save(admin);

        log.info("New tenant registered: {} with admin: {}", tenant.getSlug(), admin.getEmail());

        // Generate tokens
        return buildAuthResponse(admin, tenant);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        // Find tenant by slug
        Tenant tenant = tenantRepository.findBySlug(request.getSlug())
                .orElseThrow(() -> new RuntimeException("Invalid credentials"));

        // Find user within that tenant
        User user = userRepository
                .findByEmailAndTenantId(request.getEmail(), tenant.getId())
                .orElseThrow(() -> new RuntimeException("Invalid credentials"));

        // Validate password
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid credentials");
        }

        if (!user.isActive()) {
            throw new RuntimeException("Account is deactivated");
        }

        log.info("User logged in: {} @ tenant: {}", user.getEmail(), tenant.getSlug());

        return buildAuthResponse(user, tenant);
    }

    @Transactional
    public AuthResponse refreshToken(String refreshToken) {
        RefreshToken stored = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(() -> new RuntimeException("Invalid refresh token"));

        if (stored.isExpired()) {
            refreshTokenRepository.delete(stored);
            throw new RuntimeException("Refresh token expired, please login again");
        }

        User user = stored.getUser();
        // Delete old refresh token and issue new one
        refreshTokenRepository.delete(stored);

        return buildAuthResponse(user, user.getTenant());
    }

    private AuthResponse buildAuthResponse(User user, Tenant tenant) {
        String accessToken = jwtService.generateAccessToken(user);
        String newRefreshToken = jwtService.generateRefreshToken(user);

        // Save refresh token to DB
        RefreshToken refreshTokenEntity = RefreshToken.builder()
                .user(user)
                .token(newRefreshToken)
                .expiresAt(LocalDateTime.now().plusSeconds(refreshExpirationMs / 1000))
                .build();
        refreshTokenRepository.save(refreshTokenEntity);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .email(user.getEmail())
                .role(user.getRole().name())
                .tenantName(tenant.getName())
                .tenantSlug(tenant.getSlug())
                .build();
    }
}