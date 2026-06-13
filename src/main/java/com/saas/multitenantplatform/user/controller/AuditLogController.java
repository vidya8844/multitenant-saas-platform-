package com.saas.multitenantplatform.user.controller;

import com.saas.multitenantplatform.user.entity.AuditLog;
import com.saas.multitenantplatform.user.entity.User;
import com.saas.multitenantplatform.user.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogRepository auditLogRepository;

    // Only SUPER_ADMIN and ADMIN can view audit logs
    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public ResponseEntity<List<AuditLog>> getAuditLogs(
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(
                auditLogRepository.findAllByTenantIdOrderByCreatedAtDesc(
                        currentUser.getTenant().getId())
        );
    }
}