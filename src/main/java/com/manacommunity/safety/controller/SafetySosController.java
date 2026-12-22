package com.manacommunity.safety.controller;

import com.manacommunity.common.dto.ApiResponse;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.dto.request.GateSosTriggerRequest;
import com.manacommunity.safety.security.SafetyTenantSupport;
import com.manacommunity.safety.service.SafetySosService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/safety/sos")
@RequiredArgsConstructor
public class SafetySosController {

    private final SafetySosService safetySosService;

    @PostMapping("/trigger")
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> triggerGateSos(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody GateSosTriggerRequest req) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        req.setCommunityId(SafetyTenantSupport.resolveCommunityId(caller, req.getCommunityId()));
        var res = safetySosService.triggerGateSos(
                caller.getId(), SafetyTenantSupport.resolveDisplayName(caller, "Resident"), req);
        return ResponseEntity.ok(ApiResponse.success("Gate SOS Broadcast Activated", res));
    }
}
