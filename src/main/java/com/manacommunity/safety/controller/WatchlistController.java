package com.manacommunity.safety.controller;

import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.domain.entities.SecurityWatchlist;
import com.manacommunity.safety.security.SafetyTenantSupport;
import com.manacommunity.safety.service.WatchlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/security/watchlist")
@RequiredArgsConstructor
public class WatchlistController {

    private final WatchlistService watchlistService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<List<SecurityWatchlist>> getWatchlist(
            @RequestHeader(value = "X-Community-Id", required = false) Long communityId,
            @RequestParam(value = "activeOnly", defaultValue = "true") boolean activeOnly,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        if (activeOnly) {
            return ResponseEntity.ok(watchlistService.getActiveWatchlist(resolvedCommunityId));
        }
        return ResponseEntity.ok(watchlistService.getAllEntries(resolvedCommunityId));
    }

    @PostMapping("/request")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<SecurityWatchlist> requestEntry(
            @RequestHeader(value = "X-Community-Id", required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, String> body) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(caller, communityId);
        SecurityWatchlist entry = watchlistService.requestWatchlistEntry(
                resolvedCommunityId,
                caller.getId(),
                SafetyTenantSupport.resolveDisplayName(caller, "Security Officer"),
                body.get("subjectName"),
                body.get("phone"),
                body.get("licensePlate"),
                body.get("idProofNumber"),
                body.get("reason"),
                body.get("auditNotes")
        );
        return ResponseEntity.ok(entry);
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','SECURITY_OFFICER','OPS_MANAGER')")
    public ResponseEntity<SecurityWatchlist> reviewEntry(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long communityScope = SafetyTenantSupport.isSuperAdmin(caller) ? null : SafetyTenantSupport.resolveCommunityId(caller, null);
        boolean approve = Boolean.parseBoolean(String.valueOf(body.get("approve")));
        String notes = (String) body.get("notes");
        return ResponseEntity.ok(watchlistService.reviewWatchlistEntry(
                id, communityScope, caller.getId(), SafetyTenantSupport.resolveDisplayName(caller, "Admin"), approve, notes));
    }
}
