package com.manacommunity.safety.controller;

import com.manacommunity.common.dto.ApiResponse;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.domain.entities.ParkingViolation;
import com.manacommunity.safety.domain.enums.ViolationStatus;
import com.manacommunity.safety.dto.request.ReportParkingViolationRequest;
import com.manacommunity.safety.security.SafetyTenantSupport;
import com.manacommunity.safety.service.ParkingViolationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/safety/parking")
@RequiredArgsConstructor
public class ParkingViolationController {

    private final ParkingViolationService parkingViolationService;

    @PostMapping("/report")
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<ParkingViolation>> reportViolation(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ReportParkingViolationRequest req) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        req.setCommunityId(SafetyTenantSupport.resolveCommunityId(caller, req.getCommunityId()));
        ParkingViolation v = parkingViolationService.reportViolation(
                caller.getId(), SafetyTenantSupport.resolveDisplayName(caller, "Member"), req);
        return ResponseEntity.ok(ApiResponse.success("Violation reported", v));
    }

    @PatchMapping("/{violationId}/status")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<ParkingViolation>> updateStatus(
            @PathVariable Long violationId,
            @RequestParam ViolationStatus status,
            @RequestParam(required = false) String notes,
            @AuthenticationPrincipal UserPrincipal principal) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long communityScope = SafetyTenantSupport.isSuperAdmin(caller) ? null : SafetyTenantSupport.resolveCommunityId(caller, null);
        ParkingViolation v = parkingViolationService.updateViolationStatus(violationId, communityScope, caller.getId(), status, notes);
        return ResponseEntity.ok(ApiResponse.success("Status updated", v));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<List<ParkingViolation>>> getViolations(
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) ViolationStatus status,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(ApiResponse.success("Violations loaded",
                parkingViolationService.getViolations(resolvedCommunityId, status)));
    }
}
