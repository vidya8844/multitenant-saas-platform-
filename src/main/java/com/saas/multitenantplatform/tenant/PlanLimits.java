package com.saas.multitenantplatform.tenant;

import lombok.Getter;

@Getter
public enum PlanLimits {

    FREE(3, false, false),
    BASIC(10, true, false),
    PRO(50, true, true),
    ENTERPRISE(Integer.MAX_VALUE, true, true);

    private final int maxUsers;
    private final boolean canExportData;
    private final boolean canUseApi;

    PlanLimits(int maxUsers, boolean canExportData, boolean canUseApi) {
        this.maxUsers = maxUsers;
        this.canExportData = canExportData;
        this.canUseApi = canUseApi;
    }

    public static PlanLimits forPlan(Tenant.Plan plan) {
        return PlanLimits.valueOf(plan.name());
    }
}