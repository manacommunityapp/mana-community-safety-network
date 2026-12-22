package com.manacommunity.safety.controller;

import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.domain.entities.CabLog;
import com.manacommunity.safety.security.SafetyTenantSupport;
import com.manacommunity.safety.service.CabService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/security/cabs")
@RequiredArgsConstructor
public class CabController {

    private final CabService cabService;

    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<List<CabLog>> getActiveCabs(
            @RequestHeader(value = "X-Community-Id", required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(cabService.getActiveCabs(resolvedCommunityId));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<List<CabLog>> getAllCabLogs(
            @RequestHeader(value = "X-Community-Id", required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(cabService.getAllCabLogs(resolvedCommunityId));
    }

    @PostMapping("/entry")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<CabLog> recordCabEntry(
            @RequestHeader(value = "X-Community-Id", required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, String> body) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(caller, communityId);
        CabLog log = cabService.recordCabEntry(
                resolvedCommunityId,
                body.get("driverName"),
                body.get("cabCompany"),
                body.get("vehicleNumber"),
                body.get("flatNumber"),
                body.get("tower"),
                body.get("passengerResidentId") != null ? Long.parseLong(body.get("passengerResidentId")) : null,
                body.get("passengerName"),
                body.get("pickupType"),
                body.get("gateId") != null ? Long.parseLong(body.get("gateId")) : 1L,
                caller.getId()
        );
        return ResponseEntity.ok(log);
    }

    @PostMapping("/{id}/exit")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<CabLog> recordCabExit(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long communityScope = SafetyTenantSupport.isSuperAdmin(caller) ? null : SafetyTenantSupport.resolveCommunityId(caller, null);
        return ResponseEntity.ok(cabService.recordCabExit(id, communityScope, caller.getId()));
    }
}
