package com.poultrysaas.common.security;

public final class TenantContext {

    private static final ThreadLocal<Long> CURRENT_ORGANIZATION = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(Long organizationId) {
        CURRENT_ORGANIZATION.set(organizationId);
    }

    public static Long get() {
        return CURRENT_ORGANIZATION.get();
    }

    public static void clear() {
        CURRENT_ORGANIZATION.remove();
    }
}
