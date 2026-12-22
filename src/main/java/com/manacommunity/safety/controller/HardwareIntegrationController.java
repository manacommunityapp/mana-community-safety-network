package com.manacommunity.safety.controller;

import com.manacommunity.common.dto.ApiResponse;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.adapter.SecurityDeviceDispatcher;
import com.manacommunity.safety.domain.entities.HardwareDevice;
import com.manacommunity.safety.dto.adapter.SecurityDecisionResult;
import com.manacommunity.safety.dto.adapter.SecurityDeviceEvent;
import com.manacommunity.safety.dto.request.AnprEventRequest;
import com.manacommunity.safety.dto.request.CctvAlertRequest;
import com.manacommunity.safety.dto.request.RegisterDeviceRequest;
import com.manacommunity.safety.dto.request.RfidScanRequest;
import com.manacommunity.safety.dto.response.HardwareIntegrationResult;
import com.manacommunity.safety.security.SafetyTenantSupport;
import com.manacommunity.safety.service.IntegrationAdapterService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@RestController
@RequestMapping("/api/v1/safety/integrations")
@RequiredArgsConstructor
public class HardwareIntegrationController {

    private final IntegrationAdapterService integrationAdapterService;
    private final SecurityDeviceDispatcher deviceDispatcher;

    @Value("${safety.hardware.webhook-key:}")
    private String configuredDeviceKey;

    @PostMapping("/devices")
    @PreAuthorize("hasAnyRole('ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','SECURITY_OFFICER','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ApiResponse<HardwareDevice>> registerDevice(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RegisterDeviceRequest req) {
        req.setCommunityId(SafetyTenantSupport.resolveCommunityId(principal, req.getCommunityId()));
        return ResponseEntity.ok(ApiResponse.success("Device registered", integrationAdapterService.registerDevice(req)));
    }

    @GetMapping("/devices")
    @PreAuthorize("hasAnyRole('ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','SECURITY_OFFICER','OPS_MANAGER','FACILITY_MANAGER','SECURITY_GUARD','GUARD')")
    public ResponseEntity<ApiResponse<List<HardwareDevice>>> getDevices(
            @RequestParam(required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(ApiResponse.success("Devices loaded", integrationAdapterService.getDevices(resolvedCommunityId)));
    }

    @PostMapping("/webhook/device-event")
    public ResponseEntity<ApiResponse<SecurityDecisionResult>> onDeviceEvent(
            @RequestHeader(value = "X-Device-Key", required = false) String deviceKey,
            @RequestParam Long communityId,
            @RequestBody SecurityDeviceEvent event) {
        verifyWebhookKey(deviceKey);
        event.setCommunityId(communityId);
        SecurityDecisionResult result = deviceDispatcher.dispatch(communityId, event);
        return ResponseEntity.ok(ApiResponse.success("Device event processed via Adapter Layer", result));
    }

    @PostMapping("/webhook/anpr")
    public ResponseEntity<ApiResponse<HardwareIntegrationResult>> onAnprEvent(
            @RequestHeader(value = "X-Device-Key", required = false) String deviceKey,
            @Valid @RequestBody AnprEventRequest req) {
        verifyWebhookKey(deviceKey);
        HardwareIntegrationResult result = integrationAdapterService.processAnprEvent(req);
        return ResponseEntity.ok(ApiResponse.success("ANPR event processed", result));
    }

    @PostMapping("/webhook/rfid")
    public ResponseEntity<ApiResponse<HardwareIntegrationResult>> onRfidScan(
            @RequestHeader(value = "X-Device-Key", required = false) String deviceKey,
            @Valid @RequestBody RfidScanRequest req) {
        verifyWebhookKey(deviceKey);
        HardwareIntegrationResult result = integrationAdapterService.processRfidScan(req);
        return ResponseEntity.ok(ApiResponse.success("RFID event processed", result));
    }

    @PostMapping("/webhook/cctv")
    public ResponseEntity<ApiResponse<String>> onCctvAlert(
            @RequestHeader(value = "X-Device-Key", required = false) String deviceKey,
            @Valid @RequestBody CctvAlertRequest req) {
        verifyWebhookKey(deviceKey);
        integrationAdapterService.processCctvAlert(req);
        return ResponseEntity.ok(ApiResponse.success("CCTV alert received and dispatched to incident feed", "DISPATCHED"));
    }

    private void verifyWebhookKey(String providedKey) {
        if (configuredDeviceKey == null || configuredDeviceKey.isBlank()) {
            return;
        }
        if (providedKey == null || !MessageDigest.isEqual(
                configuredDeviceKey.getBytes(StandardCharsets.UTF_8),
                providedKey.getBytes(StandardCharsets.UTF_8))) {
            throw new UnauthorizedActionException("Invalid hardware webhook credentials");
        }
    }
}
