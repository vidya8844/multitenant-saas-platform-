package com.saas.multitenantplatform.tenant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantCacheService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final TenantRepository tenantRepository;

    private static final String PREFIX = "tenant:";
    private static final Duration TTL = Duration.ofMinutes(10);

    public Tenant getTenant(UUID tenantId) {
        String key = PREFIX + tenantId;

        // Try Redis first
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached instanceof Tenant tenant) {
            log.debug("Cache HIT for tenant: {}", tenantId);
            return tenant;
        }

        // Cache miss — load from DB
        log.debug("Cache MISS for tenant: {}", tenantId);
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found: " + tenantId));

        // Store in Redis with TTL
        redisTemplate.opsForValue().set(key, tenant, TTL);
        return tenant;
    }

    public void evictTenant(UUID tenantId) {
        String key = PREFIX + tenantId;
        redisTemplate.delete(key);
        log.info("Cache evicted for tenant: {}", tenantId);
    }

    public void updateTenantCache(Tenant tenant) {
        String key = PREFIX + tenant.getId();
        redisTemplate.opsForValue().set(key, tenant, TTL);
        log.info("Cache updated for tenant: {}", tenant.getId());
    }
}