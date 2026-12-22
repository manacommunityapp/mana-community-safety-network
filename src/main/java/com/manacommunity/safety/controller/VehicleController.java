package com.manacommunity.safety.controller;

import com.manacommunity.common.dto.ApiResponse;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.domain.entities.Vehicle;
import com.manacommunity.safety.domain.entities.VehicleAccessLog;
import com.manacommunity.safety.dto.request.RegisterVehicleRequest;
import com.manacommunity.safety.security.SafetyTenantSupport;
import com.manacommunity.safety.service.VehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/safety/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService vehicleService;

    @PostMapping("/register")
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','SECURITY_OFFICER','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<Vehicle>> registerVehicle(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RegisterVehicleRequest req) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        req.setCommunityId(SafetyTenantSupport.resolveCommunityId(caller, req.getCommunityId()));
        boolean isAdmin = SafetyTenantSupport.hasAnyRole(
                caller, "ADMIN", "COMMUNITY_ADMIN", "COMMUNITY_MGMT_ADMIN", "SUPER_ADMIN", "SECURITY_OFFICER", "OPS_MANAGER");
        if (!isAdmin || req.getResidentId() == null) {
            req.setResidentId(caller.getId());
        }
        Vehicle v = vehicleService.registerVehicle(req);
        return ResponseEntity.ok(ApiResponse.success("Vehicle registered successfully", v));
    }

    @GetMapping("/my-vehicles")
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<List<Vehicle>>> getMyVehicles(
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(caller, communityId);
        return ResponseEntity.ok(ApiResponse.success("Vehicles loaded",
                vehicleService.getResidentVehicles(resolvedCommunityId, caller.getId())));
    }

    @GetMapping("/logs")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<List<VehicleAccessLog>>> getRecentLogs(
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(ApiResponse.success("Logs loaded",
                vehicleService.getRecentVehicleLogs(resolvedCommunityId)));
    }
}
