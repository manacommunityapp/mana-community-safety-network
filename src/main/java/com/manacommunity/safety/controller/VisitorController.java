package com.manacommunity.safety.controller;

import com.manacommunity.common.dto.ApiResponse;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.domain.entities.VisitorLog;
import com.manacommunity.safety.domain.entities.VisitorPass;
import com.manacommunity.safety.dto.request.CreateVisitorPassRequest;
import com.manacommunity.safety.dto.request.VisitorActionRequest;
import com.manacommunity.safety.dto.request.WalkInVisitorRequest;
import com.manacommunity.safety.security.SafetyTenantSupport;
import com.manacommunity.safety.service.VisitorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/safety/visitors")
@RequiredArgsConstructor
public class VisitorController {

    private final VisitorService visitorService;

    @PostMapping("/pre-approved")
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<VisitorPass>> createPreApprovedPass(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateVisitorPassRequest req) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        req.setCommunityId(SafetyTenantSupport.resolveCommunityId(caller, req.getCommunityId()));
        Long residentId = caller.getId();
        String residentName = SafetyTenantSupport.resolveDisplayName(caller, "Resident");
        VisitorPass pass = visitorService.createPreApprovedPass(residentId, residentName, req);
        return ResponseEntity.ok(ApiResponse.success("Secure Opaque Visitor Pass generated", pass));
    }

    @PostMapping("/walk-in")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<VisitorPass>> createWalkIn(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody WalkInVisitorRequest req) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        req.setCommunityId(SafetyTenantSupport.resolveCommunityId(caller, req.getCommunityId()));
        Long guardId = caller.getId();
        VisitorPass pass = visitorService.createWalkInRequest(guardId, req);
        return ResponseEntity.ok(ApiResponse.success("Walk-in visitor logged and notification sent", pass));
    }

    @PostMapping("/{passId}/respond")
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<VisitorPass>> respondToWalkIn(
            @PathVariable Long passId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody VisitorActionRequest req) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long communityScope = SafetyTenantSupport.isSuperAdmin(caller) ? null : SafetyTenantSupport.resolveCommunityId(caller, null);
        boolean allowOverride = SafetyTenantSupport.hasAnyRole(caller, "ADMIN", "COMMUNITY_ADMIN", "COMMUNITY_MGMT_ADMIN", "SUPER_ADMIN");
        VisitorPass pass = visitorService.respondToWalkIn(passId, caller.getId(), communityScope, allowOverride, req.getApproved(), req.getRemarks());
        return ResponseEntity.ok(ApiResponse.success("Response recorded", pass));
    }

    @PostMapping("/check-in")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<VisitorLog>> checkIn(
            @RequestParam(required = false) Long communityId,
            @RequestParam String code,
            @RequestParam(required = false, defaultValue = "1") Long gateId,
            @RequestParam(required = false) String photoUrl,
            @AuthenticationPrincipal UserPrincipal principal) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(caller, communityId);
        VisitorLog log = visitorService.checkInByTokenOrQr(resolvedCommunityId, code, gateId, caller.getId(), photoUrl);
        return ResponseEntity.ok(ApiResponse.success("Visitor checked in successfully", log));
    }

    @PostMapping("/check-in-otp")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<VisitorLog>> checkInOtp(
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) String passToken,
            @RequestParam String otp,
            @RequestParam(required = false, defaultValue = "1") Long gateId,
            @RequestParam(required = false) String photoUrl,
            @AuthenticationPrincipal UserPrincipal principal) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(caller, communityId);
        VisitorLog log = visitorService.checkInByOtp(resolvedCommunityId, passToken, otp, gateId, caller.getId(), photoUrl);
        return ResponseEntity.ok(ApiResponse.success("Visitor OTP validated and checked in", log));
    }

    @PostMapping("/check-out/{logId}")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<VisitorLog>> checkOut(
            @PathVariable Long logId,
            @RequestParam(required = false) String exitPhotoUrl,
            @AuthenticationPrincipal UserPrincipal principal) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long communityScope = SafetyTenantSupport.isSuperAdmin(caller) ? null : SafetyTenantSupport.resolveCommunityId(caller, null);
        VisitorLog log = visitorService.checkOutVisitor(logId, communityScope, caller.getId(), exitPhotoUrl);
        return ResponseEntity.ok(ApiResponse.success("Visitor checked out", log));
    }

    @GetMapping("/my-passes")
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<List<VisitorPass>>> getMyPasses(
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(caller, communityId);
        return ResponseEntity.ok(ApiResponse.success("Passes loaded",
                visitorService.getMyVisitorPasses(resolvedCommunityId, caller.getId())));
    }

    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<List<VisitorLog>>> getActiveVisitors(
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(ApiResponse.success("Active visitors loaded",
                visitorService.getActiveVisitors(resolvedCommunityId)));
    }
}
