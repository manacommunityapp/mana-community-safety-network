package com.manacommunity.safety.controller;

import com.manacommunity.common.dto.ApiResponse;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.domain.entities.DeliveryLog;
import com.manacommunity.safety.dto.request.CollectDeliveryRequest;
import com.manacommunity.safety.dto.request.LogDeliveryRequest;
import com.manacommunity.safety.security.SafetyTenantSupport;
import com.manacommunity.safety.service.DeliveryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/safety/deliveries")
@RequiredArgsConstructor
public class DeliveryController {

    private final DeliveryService deliveryService;

    @PostMapping("/log")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<DeliveryLog>> logDeliveryArrival(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody LogDeliveryRequest req) {
        req.setCommunityId(SafetyTenantSupport.resolveCommunityId(principal, req.getCommunityId()));
        DeliveryLog log = deliveryService.logDeliveryArrival(req);
        return ResponseEntity.ok(ApiResponse.success("Delivery recorded", log));
    }

    @PostMapping("/{deliveryId}/collect")
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','SECURITY_GUARD','GUARD')")
    public ResponseEntity<ApiResponse<DeliveryLog>> collectDelivery(
            @PathVariable Long deliveryId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CollectDeliveryRequest req) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long communityScope = SafetyTenantSupport.isSuperAdmin(caller) ? null : SafetyTenantSupport.resolveCommunityId(caller, null);
        boolean allowOverride = SafetyTenantSupport.hasAnyRole(caller, "ADMIN", "COMMUNITY_ADMIN", "COMMUNITY_MGMT_ADMIN", "SUPER_ADMIN", "SECURITY_GUARD", "GUARD");
        DeliveryLog log = deliveryService.collectDelivery(deliveryId, caller.getId(), communityScope, allowOverride, req.getCollectionOtp());
        return ResponseEntity.ok(ApiResponse.success("Delivery collected successfully", log));
    }

    @GetMapping("/my-deliveries")
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','SECURITY_GUARD','GUARD')")
    public ResponseEntity<ApiResponse<List<DeliveryLog>>> getFlatDeliveries(
            @RequestParam(required = false) Long communityId,
            @RequestParam String flatNumber,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(ApiResponse.success("Deliveries loaded",
                deliveryService.getFlatDeliveries(resolvedCommunityId, flatNumber)));
    }
}
