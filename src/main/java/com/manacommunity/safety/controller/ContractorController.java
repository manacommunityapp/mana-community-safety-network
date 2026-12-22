package com.manacommunity.safety.controller;

import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.domain.entities.ContractorPass;
import com.manacommunity.safety.security.SafetyTenantSupport;
import com.manacommunity.safety.service.ContractorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/security/contractors")
@RequiredArgsConstructor
public class ContractorController {

    private final ContractorService contractorService;

    @GetMapping
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<List<ContractorPass>> getContractorPasses(
            @RequestHeader(value = "X-Community-Id", required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(contractorService.getContractorPasses(resolvedCommunityId));
    }

    @PostMapping("/create")
    @PreAuthorize("hasAnyRole('RESIDENT','USER','OWNER','TENANT','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ContractorPass> createContractorPass(
            @RequestHeader(value = "X-Community-Id", required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(caller, communityId);
        int workers = body.get("workerCount") != null ? Integer.parseInt(String.valueOf(body.get("workerCount"))) : 1;
        ContractorPass pass = contractorService.createContractorPass(
                resolvedCommunityId,
                (String) body.get("contractorName"),
                (String) body.get("vendorCompanyName"),
                (String) body.get("flatNumber"),
                (String) body.get("tower"),
                (String) body.get("workCategory"),
                workers,
                (String) body.get("workerDetails"),
                LocalDateTime.now(),
                LocalDateTime.now().plusDays(14),
                caller.getId()
        );
        return ResponseEntity.ok(pass);
    }

    @PostMapping("/{id}/entry")
    @PreAuthorize("hasAnyRole('SECURITY_GUARD','GUARD','SECURITY_OFFICER','ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','OPS_MANAGER','FACILITY_MANAGER')")
    public ResponseEntity<ContractorPass> recordEntry(
            @PathVariable Long id,
            @RequestParam(value = "gateId", defaultValue = "1") Long gateId,
            @AuthenticationPrincipal UserPrincipal principal) {
        UserPrincipal caller = SafetyTenantSupport.requirePrincipal(principal);
        Long communityScope = SafetyTenantSupport.isSuperAdmin(caller) ? null : SafetyTenantSupport.resolveCommunityId(caller, null);
        return ResponseEntity.ok(contractorService.recordContractorGateEntry(id, communityScope, gateId, caller.getId()));
    }
}
