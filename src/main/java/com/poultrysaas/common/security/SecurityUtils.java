package com.poultrysaas.common.security;

import com.poultrysaas.common.exception.UnauthorizedException;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<UserPrincipal> currentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }

    public static UserPrincipal currentUser() {
        return currentPrincipal().orElseThrow(() -> new UnauthorizedException("Authentication is required"));
    }

    public static String currentUsername() {
        return currentUser().getUsername();
    }

    public static Long currentOrganizationId() {
        return currentUser().getOrganizationId();
    }

    public static boolean isSuperAdmin() {
        return currentPrincipal().map(principal -> principal.hasRole("SUPER_ADMIN")).orElse(false);
    }
}
