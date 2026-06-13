package com.saas.multitenantplatform.user.service;

import com.saas.multitenantplatform.common.AuditEventProducer;
import com.saas.multitenantplatform.tenant.PlanLimits;
import com.saas.multitenantplatform.tenant.Tenant;
import com.saas.multitenantplatform.tenant.TenantRepository;
import com.saas.multitenantplatform.user.dto.InviteUserRequest;
import com.saas.multitenantplatform.user.dto.UserResponse;
import com.saas.multitenantplatform.user.entity.User;
import com.saas.multitenantplatform.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditEventProducer auditEventProducer;

    public List<UserResponse> getAllUsersInTenant(UUID tenantId) {
        return userRepository.findAllByTenantId(tenantId)
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional
    public UserResponse inviteUser(UUID tenantId,
                                   InviteUserRequest request,
                                   User invitedBy) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

        PlanLimits limits = PlanLimits.forPlan(tenant.getPlan());
        long currentUserCount = userRepository.countByTenantId(tenantId);

        if (currentUserCount >= limits.getMaxUsers()) {
            throw new RuntimeException(
                    "User limit reached for your plan (" + tenant.getPlan() + "). " +
                            "Max users: " + limits.getMaxUsers() + ". Please upgrade your plan."
            );
        }

        if (request.getRole() == User.Role.SUPER_ADMIN &&
                invitedBy.getRole() != User.Role.SUPER_ADMIN) {
            throw new RuntimeException(
                    "Only SUPER_ADMIN can assign SUPER_ADMIN role");
        }

        if (userRepository.existsByEmailAndTenantId(request.getEmail(), tenantId)) {
            throw new RuntimeException(
                    "User with this email already exists in your organization");
        }

        User newUser = User.builder()
                .tenant(tenant)
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(request.getRole())
                .active(true)
                .build();

        newUser = userRepository.save(newUser);

        // Publish audit event to Kafka
        auditEventProducer.publish(
                tenantId.toString(),
                invitedBy.getId().toString(),
                "USER_INVITED",
                "User",
                newUser.getId().toString(),
                "Invited " + newUser.getEmail() + " as " + newUser.getRole()
        );

        return UserResponse.from(newUser);
    }

    @Transactional
    public UserResponse deactivateUser(UUID tenantId,
                                       UUID userId,
                                       User requestedBy) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!target.getTenant().getId().equals(tenantId)) {
            throw new RuntimeException("Access denied");
        }

        if (target.getId().equals(requestedBy.getId())) {
            throw new RuntimeException("Cannot deactivate your own account");
        }

        target.setActive(false);
        userRepository.save(target);

        // Publish audit event to Kafka
        auditEventProducer.publish(
                tenantId.toString(),
                requestedBy.getId().toString(),
                "USER_DEACTIVATED",
                "User",
                target.getId().toString(),
                "Deactivated " + target.getEmail()
        );

        return UserResponse.from(target);
    }
}