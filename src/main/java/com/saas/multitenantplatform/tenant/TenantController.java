package com.saas.multitenantplatform.tenant;

import com.saas.multitenantplatform.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantRepository tenantRepository;
    private final TenantCacheService tenantCacheService;

    // Get current tenant info (uses Redis cache)
    @GetMapping("/me")
    public ResponseEntity<Tenant> getMyTenant(
            @AuthenticationPrincipal User currentUser) {
        Tenant tenant = tenantCacheService
                .getTenant(currentUser.getTenant().getId());
        return ResponseEntity.ok(tenant);
    }

    // Upgrade plan — SUPER_ADMIN only
    @PatchMapping("/plan")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, String>> upgradePlan(
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal User currentUser) {

        Tenant tenant = tenantRepository
                .findById(currentUser.getTenant().getId())
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

        Tenant.Plan newPlan = Tenant.Plan.valueOf(body.get("plan").toUpperCase());
        tenant.setPlan(newPlan);
        tenantRepository.save(tenant);

        // Evict cache so next request loads fresh data
        tenantCacheService.evictTenant(tenant.getId());

        return ResponseEntity.ok(Map.of(
                "message", "Plan upgraded to " + newPlan,
                "tenantSlug", tenant.getSlug(),
                "newPlan", newPlan.name()
        ));
    }
}