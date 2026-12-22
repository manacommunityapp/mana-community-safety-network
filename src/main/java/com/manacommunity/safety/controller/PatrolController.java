package com.manacommunity.safety.controller;

import com.manacommunity.common.dto.ApiResponse;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.domain.entities.PatrolLog;
import com.manacommunity.safety.domain.entities.PatrolRoute;
import com.manacommunity.safety.dto.request.CreatePatrolRouteRequest;
import com.manacommunity.safety.dto.request.ScanCheckpointRequest;
import com.manacommunity.safety.security.SafetyTenantSupport;
import com.manacommunity.safety.service.PatrolService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/safety/patrols")
@RequiredArgsConstructor
public class PatrolController {

    private final PatrolService patrolService;

    @PostMapping("/routes")
    @PreAuthorize("hasAnyRole('ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','SECURITY_OFFICER','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<PatrolRoute>> createRoute(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreatePatrolRouteRequest req) {
        req.setCommunityId(SafetyTenantSupport.resolveCommunityId(principal, req.getCommunityId()));
        return ResponseEntity.ok(ApiResponse.success("Route created", patrolService.createRoute(req)));
    }

    @PostMapping("/routes/{routeId}/start")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<PatrolLog>> startPatrol(
            @RequestParam(required = false) Long communityId,
            @PathVariable Long routeId,
            @AuthenticationPrincipal UserPrincipal principal) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(caller, communityId);
        PatrolLog log = patrolService.startPatrol(
                resolvedCommunityId, routeId, caller.getId(), SafetyTenantSupport.resolveDisplayName(caller, "Guard"));
        return ResponseEntity.ok(ApiResponse.success("Patrol started", log));
    }

    @PostMapping("/checkpoints/scan")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<PatrolLog>> scanCheckpoint(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ScanCheckpointRequest req) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long communityScope = SafetyTenantSupport.isSuperAdmin(caller) ? null : SafetyTenantSupport.resolveCommunityId(caller, null);
        return ResponseEntity.ok(ApiResponse.success("Checkpoint recorded", patrolService.scanCheckpoint(req, communityScope)));
    }

    @GetMapping("/routes")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<List<PatrolRoute>>> getRoutes(
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(ApiResponse.success("Routes loaded", patrolService.getRoutes(resolvedCommunityId)));
    }
}
