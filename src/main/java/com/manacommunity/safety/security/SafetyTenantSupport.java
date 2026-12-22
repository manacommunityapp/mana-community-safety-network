package com.manacommunity.safety.security;

import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.user.security.UserPrincipal;
import org.springframework.security.core.GrantedAuthority;

/**
 * Centralizes Fail-Closed authentication and tenant-isolation checks for safety-network controllers and services.
 * Ensures supplied communityId parameters or X-Community-Id headers cannot override the verified principal tenant
 * unless the caller holds ROLE_SUPER_ADMIN.
 */
public final class SafetyTenantSupport {

    private SafetyTenantSupport() {
    }

    public static UserPrincipal requirePrincipal(UserPrincipal principal) {
        if (principal == null || principal.getId() == null) {
            throw new UnauthorizedActionException("Authentication required");
        }
        return principal;
    }

    public static boolean isSuperAdmin(UserPrincipal principal) {
        if (principal == null || principal.getAuthorities() == null) {
            return false;
        }
        for (GrantedAuthority authority : principal.getAuthorities()) {
            String role = authority.getAuthority();
            if ("ROLE_SUPER_ADMIN".equalsIgnoreCase(role) || "SUPER_ADMIN".equalsIgnoreCase(role)) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasAnyRole(UserPrincipal principal, String... roles) {
        if (principal == null || principal.getAuthorities() == null) {
            return false;
        }
        for (GrantedAuthority authority : principal.getAuthorities()) {
            String actual = authority.getAuthority();
            if (actual == null) {
                continue;
            }
            String normalizedActual = actual.startsWith("ROLE_") ? actual.substring(5) : actual;
            for (String role : roles) {
                String normalizedExpected = role.startsWith("ROLE_") ? role.substring(5) : role;
                if (normalizedActual.equalsIgnoreCase(normalizedExpected)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static Long resolveCommunityId(UserPrincipal principal, Long requestedCommunityId) {
        UserPrincipal caller = requirePrincipal(principal);
        if (isSuperAdmin(caller)) {
            if (requestedCommunityId != null) {
                return requestedCommunityId;
            }
            if (caller.getCommunityId() != null) {
                return caller.getCommunityId();
            }
            throw new UnauthorizedActionException("Community scope is required");
        }

        Long callerCommunityId = caller.getCommunityId();
        if (callerCommunityId == null) {
            throw new UnauthorizedActionException("Authenticated user is not bound to a community");
        }
        if (requestedCommunityId != null && !requestedCommunityId.equals(callerCommunityId)) {
            throw new UnauthorizedActionException("Cross-community access denied");
        }
        return callerCommunityId;
    }

    public static void verifySameCommunity(UserPrincipal principal, Long entityCommunityId, String entityName) {
        UserPrincipal caller = requirePrincipal(principal);
        if (isSuperAdmin(caller)) {
            return;
        }
        Long callerCommunityId = caller.getCommunityId();
        if (callerCommunityId == null || entityCommunityId == null || !callerCommunityId.equals(entityCommunityId)) {
            throw new UnauthorizedActionException("Cross-community access denied for " + entityName);
        }
    }

    public static String resolveDisplayName(UserPrincipal principal, String fallback) {
        UserPrincipal caller = requirePrincipal(principal);
        if (caller.getUser() != null && caller.getUser().getFullName() != null && !caller.getUser().getFullName().isBlank()) {
            return caller.getUser().getFullName();
        }
        return caller.getUsername() != null ? caller.getUsername() : fallback;
    }

    public static String resolveRole(UserPrincipal principal, String fallback) {
        UserPrincipal caller = requirePrincipal(principal);
        if (caller.getUser() != null && caller.getUser().getRole() != null) {
            return caller.getUser().getRole();
        }
        if (caller.getAuthorities() != null && !caller.getAuthorities().isEmpty()) {
            return caller.getAuthorities().iterator().next().getAuthority();
        }
        return fallback;
    }
}
