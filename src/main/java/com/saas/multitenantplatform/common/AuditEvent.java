package com.saas.multitenantplatform.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AuditEvent {
    private String tenantId;
    private String userId;
    private String action;
    private String entityType;
    private String entityId;
    private String details;
    private LocalDateTime occurredAt;
}