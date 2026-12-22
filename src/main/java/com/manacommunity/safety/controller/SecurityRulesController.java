package com.manacommunity.safety.controller;

import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.domain.entities.SecurityAccessRule;
import com.manacommunity.safety.domain.enums.VisitorType;
import com.manacommunity.safety.repository.SecurityAccessRuleRepository;
import com.manacommunity.safety.security.SafetyTenantSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/security/rules")
@RequiredArgsConstructor
public class SecurityRulesController {

    private final SecurityAccessRuleRepository ruleRepository;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','SECURITY_OFFICER','OPS_MANAGER','FACILITY_MANAGER','SECURITY_GUARD','GUARD')")
    public ResponseEntity<List<SecurityAccessRule>> getRules(
            @RequestHeader(value = "X-Community-Id", required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(ruleRepository.findByCommunityIdAndIsActiveTrue(resolvedCommunityId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','COMMUNITY_ADMIN','COMMUNITY_MGMT_ADMIN','SUPER_ADMIN','SECURITY_OFFICER','OPS_MANAGER')")
    public ResponseEntity<SecurityAccessRule> createRule(
            @RequestHeader(value = "X-Community-Id", required = false) Long communityId,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body) {
        Long resolvedCommunityId = SafetyTenantSupport.resolveCommunityId(principal, communityId);
        SecurityAccessRule rule = SecurityAccessRule.builder()
                .communityId(resolvedCommunityId)
                .ruleName((String) body.get("ruleName"))
                .visitorType(body.get("visitorType") != null ? VisitorType.valueOf((String) body.get("visitorType")) : null)
                .startHour(body.get("startHour") != null ? Integer.parseInt(String.valueOf(body.get("startHour"))) : null)
                .endHour(body.get("endHour") != null ? Integer.parseInt(String.valueOf(body.get("endHour"))) : null)
                .requireAdminApproval(body.get("requireAdminApproval") != null && Boolean.parseBoolean(String.valueOf(body.get("requireAdminApproval"))))
                .requireManualVerification(body.get("requireManualVerification") != null && Boolean.parseBoolean(String.valueOf(body.get("requireManualVerification"))))
                .blockAccess(body.get("blockAccess") != null && Boolean.parseBoolean(String.valueOf(body.get("blockAccess"))))
                .isActive(true)
                .description((String) body.get("description"))
                .build();

        return ResponseEntity.ok(ruleRepository.save(rule));
    }
}
