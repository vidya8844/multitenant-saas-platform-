package com.saas.multitenantplatform.user.controller;

import com.saas.multitenantplatform.user.dto.InviteUserRequest;
import com.saas.multitenantplatform.user.dto.UserResponse;
import com.saas.multitenantplatform.user.entity.User;
import com.saas.multitenantplatform.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // Any authenticated user can list their tenant's users
    @GetMapping
    public ResponseEntity<List<UserResponse>> getUsers(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(
                userService.getAllUsersInTenant(currentUser.getTenant().getId())
        );
    }

    // Only SUPER_ADMIN or ADMIN can invite users
    @PostMapping("/invite")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<UserResponse> inviteUser(
            @Valid @RequestBody InviteUserRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(
                userService.inviteUser(
                        currentUser.getTenant().getId(), request, currentUser)
        );
    }

    // Only SUPER_ADMIN or ADMIN can deactivate users
    @PatchMapping("/{userId}/deactivate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<UserResponse> deactivateUser(
            @PathVariable UUID userId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(
                userService.deactivateUser(
                        currentUser.getTenant().getId(), userId, currentUser)
        );
    }
}