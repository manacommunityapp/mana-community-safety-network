package com.manacommunity.safety.controller;

import com.manacommunity.common.dto.ApiResponse;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.domain.entities.DomesticStaff;
import com.manacommunity.safety.domain.entities.StaffAttendanceLog;
import com.manacommunity.safety.dto.request.RegisterStaffRequest;
import com.manacommunity.safety.dto.request.StaffClockInOutRequest;
import com.manacommunity.safety.security.SafetyTenantSupport;
import com.manacommunity.safety.service.StaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/safety/staff")
@RequiredArgsConstructor
public class StaffController {

    private final StaffService staffService;

    @PostMapping("/register")
    @PreAuthorize("hasAnyRole('ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','SECURITY_OFFICER','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<DomesticStaff>> registerStaff(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RegisterStaffRequest req) {
        req.setCommunityId(SafetyTenantSupport.resolveCommunityId(principal, req.getCommunityId()));
        DomesticStaff staff = staffService.registerStaff(req);
        return ResponseEntity.ok(ApiResponse.success("Staff member registered", staff));
    }

    @PostMapping("/clock")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<StaffAttendanceLog>> handleClockInOut(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody StaffClockInOutRequest req) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long communityScope = SafetyTenantSupport.isSuperAdmin(caller) ? null : SafetyTenantSupport.resolveCommunityId(caller, null);
        StaffAttendanceLog log = staffService.handleClockInOut(req, communityScope);
        return ResponseEntity.ok(ApiResponse.success("Attendance updated", log));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<List<DomesticStaff>>> getStaff(
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(ApiResponse.success("Staff loaded", staffService.getCommunityStaff(resolvedCommunityId)));
    }
}
