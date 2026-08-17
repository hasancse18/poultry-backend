package com.poultrysaas.common.security;

import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.organization.repository.OrganizationRepository;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Organization-type-aware authorization used from {@code @PreAuthorize} SpEL
 * expressions. Tenant isolation is never weakened: the organization is always
 * derived from the authenticated principal.
 *
 * <p>Management access (dealers, farmers, inventory) is granted to
 * ORGANIZATION_ADMIN and MANAGER in every organization. In a DEALER-type
 * organization (independent dealer tenant) the DEALER role is also granted
 * management access because the organization itself is the dealer's business.
 * In a POULTRY_COMPANY organization the DEALER role stays restricted to its
 * assigned dealer scope (no management access). Product management is reserved
 * for ORGANIZATION_ADMIN and MANAGER in both modes.</p>
 */
@Component("authorizationService")
public class AuthorizationService {

    private final OrganizationRepository organizationRepository;

    public AuthorizationService(OrganizationRepository organizationRepository) {
        this.organizationRepository = organizationRepository;
    }

    public boolean canManageDealers() {
        return hasManagementAccess();
    }

    public boolean canManageFarmers() {
        return hasManagementAccess();
    }

    public boolean canManageProducts() {
        Optional<UserPrincipal> principal = SecurityUtils.currentPrincipal();
        if (principal.isEmpty()) {
            return false;
        }
        UserPrincipal user = principal.get();
        return user.hasRole("ORGANIZATION_ADMIN") || user.hasRole("MANAGER");
    }

    public boolean canManageInventory() {
        return hasManagementAccess();
    }

    /**
     * Vouchers (create/confirm/post/cancel) are an accounting workflow open to
     * organization roles, accountants, and dealers (in both org modes; the
     * dealer scope is enforced at the service level).
     */
    public boolean canManageVouchers() {
        Optional<UserPrincipal> principal = SecurityUtils.currentPrincipal();
        if (principal.isEmpty()) {
            return false;
        }
        UserPrincipal user = principal.get();
        return user.hasRole("ORGANIZATION_ADMIN") || user.hasRole("MANAGER")
                || user.hasRole("ACCOUNTANT") || user.hasRole("DEALER");
    }

    /**
     * Batch creation/updates are management-level operations. Dealers may view
     * farmer batches but never silently modify them.
     */
    public boolean canManageBatches() {
        return hasManagementAccess();
    }

    /**
     * Daily records are recorded by the farmer themself (own scope enforced at
     * the service level) or by management.
     */
    public boolean canManageDailyRecords() {
        Optional<UserPrincipal> principal = SecurityUtils.currentPrincipal();
        if (principal.isEmpty()) {
            return false;
        }
        UserPrincipal user = principal.get();
        return user.hasRole("FARMER") || hasManagementAccess();
    }

    /**
     * Broker CRUD is a dealer-business workflow open to organization roles and
     * dealers (in both org modes; tenant scope is enforced at the service).
     */
    public boolean canManageBrokers() {
        return isDealerBusinessRole();
    }

    /**
     * Recording a farmer poultry sale is done by the farmer themself (own scope
     * enforced at the service level) or by management (dealer receiving).
     */
    public boolean canRecordPoultrySale() {
        Optional<UserPrincipal> principal = SecurityUtils.currentPrincipal();
        if (principal.isEmpty()) {
            return false;
        }
        UserPrincipal user = principal.get();
        return user.hasRole("FARMER") || hasManagementAccess();
    }

    /**
     * Selling poultry lots to brokers is a dealer-business workflow open to
     * organization roles and dealers in both org modes.
     */
    public boolean canSellPoultryLots() {
        return isDealerBusinessRole();
    }

    /**
     * Return approval/rejection/completion is performed by the dealer or by
     * management. Dealers are granted this in both org modes; in a
     * POULTRY_COMPANY organization the service restricts them to their own
     * farmers' returns.
     */
    public boolean canManageReturns() {
        Optional<UserPrincipal> principal = SecurityUtils.currentPrincipal();
        if (principal.isEmpty()) {
            return false;
        }
        UserPrincipal user = principal.get();
        return user.hasRole("DEALER") || hasManagementAccess();
    }

    /**
     * Return requests are raised by the farmer themself (own scope enforced at
     * the service level) or by management on their behalf.
     */
    public boolean canCreateReturn() {
        Optional<UserPrincipal> principal = SecurityUtils.currentPrincipal();
        if (principal.isEmpty()) {
            return false;
        }
        UserPrincipal user = principal.get();
        return user.hasRole("FARMER") || hasManagementAccess();
    }

    /**
     * Farmer and broker payments are an accounting workflow open to
     * organization roles, accountants and dealers (both org modes; scope is
     * enforced at the service level).
     */
    public boolean canManagePayments() {
        Optional<UserPrincipal> principal = SecurityUtils.currentPrincipal();
        if (principal.isEmpty()) {
            return false;
        }
        UserPrincipal user = principal.get();
        return user.hasRole("ORGANIZATION_ADMIN") || user.hasRole("MANAGER")
                || user.hasRole("ACCOUNTANT") || user.hasRole("DEALER");
    }

    private boolean isDealerBusinessRole() {
        Optional<UserPrincipal> principal = SecurityUtils.currentPrincipal();
        if (principal.isEmpty()) {
            return false;
        }
        UserPrincipal user = principal.get();
        return user.hasRole("ORGANIZATION_ADMIN") || user.hasRole("MANAGER")
                || user.hasRole("DEALER");
    }

    private boolean hasManagementAccess() {
        Optional<UserPrincipal> principal = SecurityUtils.currentPrincipal();
        if (principal.isEmpty()) {
            return false;
        }
        UserPrincipal user = principal.get();
        if (user.hasRole("ORGANIZATION_ADMIN") || user.hasRole("MANAGER")) {
            return true;
        }
        if (user.hasRole("DEALER")) {
            return isDealerOrganization(user.getOrganizationId());
        }
        return false;
    }

    private boolean isDealerOrganization(Long organizationId) {
        if (organizationId == null) {
            return false;
        }
        return organizationRepository.findTypeById(organizationId)
                .map(type -> type == OrganizationType.DEALER)
                .orElse(false);
    }
}
