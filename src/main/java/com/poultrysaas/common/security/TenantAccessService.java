package com.poultrysaas.common.security;

import com.poultrysaas.common.entity.TenantScoped;
import com.poultrysaas.common.exception.ForbiddenException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.exception.TenantAccessDeniedException;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Central tenant-isolation enforcement. The organization is always derived from
 * the authenticated principal (never from the request), and every tenant-scoped
 * access funnels through here so a tenant-context bug cannot leak data.
 */
@Service
public class TenantAccessService {

    public Long requiredOrganizationId() {
        Long organizationId = SecurityUtils.currentOrganizationId();
        if (organizationId == null) {
            throw new TenantAccessDeniedException("Operation requires an organization context");
        }
        return organizationId;
    }

    public void requireOrganization(Long organizationId) {
        if (organizationId == null || !organizationId.equals(requiredOrganizationId())) {
            throw new TenantAccessDeniedException();
        }
    }

    public <T extends TenantScoped> T requireTenantEntity(Optional<T> entity) {
        if (entity.isEmpty()) {
            throw new ResourceNotFoundException("Resource not found");
        }
        T value = entity.get();
        requireOrganization(value.getOrganizationId());
        return value;
    }

    /**
     * DEALER-scoped users may only access their own dealer record; organization
     * level roles pass after the tenant check.
     */
    public void assertDealerAccess(Long dealerId) {
        if (SecurityUtils.isSuperAdmin()) {
            return;
        }
        UserPrincipal user = SecurityUtils.currentUser();
        if (user.getDealerId() != null && !user.getDealerId().equals(dealerId)) {
            throw new ForbiddenException("You can only access your own dealer data");
        }
    }

    /**
     * FARMER-scoped users may only access their own record; DEALER-scoped users
     * may only access farmers assigned to their dealer; organization level roles
     * pass after the tenant check.
     */
    public void assertFarmerAccess(Long farmerId, Long farmerDealerId) {
        if (SecurityUtils.isSuperAdmin()) {
            return;
        }
        UserPrincipal user = SecurityUtils.currentUser();
        if (user.getFarmerId() != null) {
            if (!user.getFarmerId().equals(farmerId)) {
                throw new ForbiddenException("You can only access your own farmer data");
            }
        } else if (user.getDealerId() != null) {
            if (farmerDealerId == null || !user.getDealerId().equals(farmerDealerId)) {
                throw new ForbiddenException("You can only access farmers assigned to your dealer");
            }
        }
    }
}
