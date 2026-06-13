package com.saas.multitenantplatform.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.saas.multitenantplatform.config.KafkaConfig;
import com.saas.multitenantplatform.tenant.Tenant;
import com.saas.multitenantplatform.tenant.TenantRepository;
import com.saas.multitenantplatform.user.entity.AuditLog;
import com.saas.multitenantplatform.user.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditEventConsumer {

    private final AuditLogRepository auditLogRepository;
    private final TenantRepository tenantRepository;
    private final ObjectMapper objectMapper = buildMapper();

    private static ObjectMapper buildMapper() {
        ObjectMapper m = new ObjectMapper();
        m.registerModule(new JavaTimeModule());
        m.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return m;
    }

    @KafkaListener(
            topics = KafkaConfig.AUDIT_TOPIC,
            groupId = "saas-audit-consumer"
    )
    public void consume(String message) {
        try {
            AuditEvent event = objectMapper.readValue(message, AuditEvent.class);
            log.info("Consumed audit event: {} for tenant: {}",
                    event.getAction(), event.getTenantId());

            Tenant tenant = tenantRepository
                    .findById(UUID.fromString(event.getTenantId()))
                    .orElse(null);

            if (tenant == null) {
                log.warn("Tenant not found for audit event: {}", event.getTenantId());
                return;
            }

            AuditLog auditLog = AuditLog.builder()
                    .tenant(tenant)
                    .userId(event.getUserId() != null
                            ? UUID.fromString(event.getUserId()) : null)
                    .action(event.getAction())
                    .entityType(event.getEntityType())
                    .entityId(event.getEntityId())
                    .details(event.getDetails())
                    .build();

            auditLogRepository.save(auditLog);
            log.info("Audit log saved: {} for tenant: {}",
                    event.getAction(), tenant.getSlug());

        } catch (Exception e) {
            log.error("Failed to process audit event: {}", e.getMessage());
        }
    }
}