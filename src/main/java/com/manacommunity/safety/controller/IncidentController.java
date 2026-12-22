package com.manacommunity.safety.controller;

import com.manacommunity.common.dto.ApiResponse;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.domain.entities.IncidentUpdate;
import com.manacommunity.safety.domain.entities.SafetyIncident;
import com.manacommunity.safety.dto.request.CreateSafetyIncidentRequest;
import com.manacommunity.safety.dto.request.UpdateIncidentStatusRequest;
import com.manacommunity.safety.security.SafetyTenantSupport;
import com.manacommunity.safety.service.IncidentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/safety/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentService incidentService;

    @PostMapping
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<SafetyIncident>> reportIncident(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateSafetyIncidentRequest req) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        req.setCommunityId(SafetyTenantSupport.resolveCommunityId(caller, req.getCommunityId()));
        SafetyIncident incident = incidentService.reportIncident(
                caller.getId(), SafetyTenantSupport.resolveDisplayName(caller, "Member"), req);
        return ResponseEntity.ok(ApiResponse.success("Incident reported", incident));
    }

    @PatchMapping("/{incidentId}/status")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<SafetyIncident>> updateStatus(
            @PathVariable Long incidentId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateIncidentStatusRequest req) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long communityScope = SafetyTenantSupport.isSuperAdmin(caller) ? null : SafetyTenantSupport.resolveCommunityId(caller, null);
        SafetyIncident incident = incidentService.updateIncidentStatus(
                incidentId,
                communityScope,
                SafetyTenantSupport.resolveDisplayName(caller, "Staff"),
                SafetyTenantSupport.resolveRole(caller, "STAFF"),
                req);
        return ResponseEntity.ok(ApiResponse.success("Incident updated", incident));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<List<SafetyIncident>>> getIncidents(
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(ApiResponse.success("Incidents loaded", incidentService.getIncidents(resolvedCommunityId)));
    }

    @GetMapping("/{incidentId}/updates")
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<List<IncidentUpdate>>> getUpdates(
            @PathVariable Long incidentId,
            @AuthenticationPrincipal UserPrincipal principal) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long communityScope = SafetyTenantSupport.isSuperAdmin(caller) ? null : SafetyTenantSupport.resolveCommunityId(caller, null);
        return ResponseEntity.ok(ApiResponse.success("Updates loaded", incidentService.getIncidentUpdates(incidentId, communityScope)));
    }
}
