package com.manacommunity.safety;

import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.model.Community;
import com.manacommunity.common.user.model.AppUser;
import com.manacommunity.common.user.security.UserPrincipal;
import com.manacommunity.safety.controller.*;
import com.manacommunity.safety.domain.entities.*;
import com.manacommunity.safety.domain.enums.*;
import com.manacommunity.safety.dto.request.*;
import com.manacommunity.safety.repository.*;
import com.manacommunity.safety.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SafetyTenantIsolationTest {

    @Mock
    private VisitorPassRepository visitorPassRepository;
    @Mock
    private VisitorLogRepository visitorLogRepository;
    @Mock
    private SimpMessagingTemplate messagingTemplate;
    @Mock
    private WatchlistService watchlistService;
    @Mock
    private SecurityEventService securityEventService;
    @Mock
    private SecurityAuditService auditService;
    @Mock
    private SecurityRulesEngine rulesEngine;
    @Mock
    private DeliveryLogRepository deliveryLogRepository;
    @Mock
    private DomesticStaffRepository domesticStaffRepository;
    @Mock
    private StaffAttendanceLogRepository staffAttendanceLogRepository;
    @Mock
    private CabLogRepository cabLogRepository;
    @Mock
    private ContractorPassRepository contractorPassRepository;
    @Mock
    private SafetyIncidentRepository incidentRepository;
    @Mock
    private IncidentUpdateRepository updateRepository;
    @Mock
    private PatrolRouteRepository patrolRouteRepository;
    @Mock
    private PatrolLogRepository patrolLogRepository;
    @Mock
    private PatrolCheckpointRepository patrolCheckpointRepository;
    @Mock
    private ParkingViolationRepository parkingViolationRepository;

    private UserPrincipal principal(Long userId, Long communityId, String role) {
        Community community = new Community();
        community.setId(communityId);
        AppUser user = new AppUser();
        user.setId(userId);
        user.setFullName("Test User " + userId);
        user.setRole(role);
        user.setCommunity(community);
        return new UserPrincipal(
                userId,
                "user" + userId + "@mana.test",
                "hash",
                List.of(new SimpleGrantedAuthority("ROLE_" + role)),
                user
        );
    }

    @Test
    void visitorControllerRejectsNullPrincipalAndCrossCommunityParams() {
        VisitorService service = new VisitorService(
                visitorPassRepository, visitorLogRepository, messagingTemplate,
                watchlistService, securityEventService, auditService, rulesEngine);
        VisitorController controller = new VisitorController(service);

        CreateVisitorPassRequest req = new CreateVisitorPassRequest();
        req.setCommunityId(2L);
        req.setFlatNumber("A-101");
        req.setVisitorName("Alex");
        req.setVisitorType(VisitorType.GUEST);
        req.setPassType(PassType.ONE_TIME);

        assertThrows(UnauthorizedActionException.class,
                () -> controller.createPreApprovedPass(null, req));

        UserPrincipal community1Resident = principal(10L, 1L, "RESIDENT");
        assertThrows(UnauthorizedActionException.class,
                () -> controller.createPreApprovedPass(community1Resident, req));
        assertThrows(UnauthorizedActionException.class,
                () -> controller.getMyPasses(2L, community1Resident));
    }

    @Test
    void visitorWalkInAndCheckoutRejectCrossCommunityIdsAndNonOwner() {
        VisitorService service = new VisitorService(
                visitorPassRepository, visitorLogRepository, messagingTemplate,
                watchlistService, securityEventService, auditService, rulesEngine);

        VisitorPass passInCommunity2 = VisitorPass.builder()
                .id(55L)
                .communityId(2L)
                .residentId(200L)
                .build();
        when(visitorPassRepository.findById(55L)).thenReturn(Optional.of(passInCommunity2));

        assertThrows(UnauthorizedActionException.class,
                () -> service.respondToWalkIn(55L, 200L, 1L, false, true, "ok"));

        VisitorPass passOwnedByAnotherResident = VisitorPass.builder()
                .id(56L)
                .communityId(1L)
                .residentId(200L)
                .build();
        when(visitorPassRepository.findById(56L)).thenReturn(Optional.of(passOwnedByAnotherResident));

        assertThrows(UnauthorizedActionException.class,
                () -> service.respondToWalkIn(56L, 10L, 1L, false, true, "ok"));

        VisitorLog logInCommunity2 = VisitorLog.builder().id(88L).communityId(2L).build();
        when(visitorLogRepository.findById(88L)).thenReturn(Optional.of(logInCommunity2));

        assertThrows(UnauthorizedActionException.class,
                () -> service.checkOutVisitor(88L, 1L, 99L, null));
    }

    @Test
    void deliveryStaffCabContractorPatrolAndIncidentRejectCrossCommunityIds() {
        DeliveryService deliveryService = new DeliveryService(deliveryLogRepository, messagingTemplate);
        when(deliveryLogRepository.findById(11L)).thenReturn(Optional.of(
                DeliveryLog.builder().id(11L).communityId(2L).residentId(10L).collectionOtp("1234").build()));
        assertThrows(UnauthorizedActionException.class,
                () -> deliveryService.collectDelivery(11L, 10L, 1L, false, "1234"));

        StaffService staffService = new StaffService(domesticStaffRepository, staffAttendanceLogRepository);
        when(domesticStaffRepository.findById(22L)).thenReturn(Optional.of(
                DomesticStaff.builder().id(22L).communityId(2L).build()));
        StaffClockInOutRequest clockReq = new StaffClockInOutRequest();
        clockReq.setStaffId(22L);
        assertThrows(UnauthorizedActionException.class,
                () -> staffService.handleClockInOut(clockReq, 1L));

        CabService cabService = new CabService(cabLogRepository, securityEventService, auditService);
        when(cabLogRepository.findById(33L)).thenReturn(Optional.of(
                CabLog.builder().id(33L).communityId(2L).build()));
        assertThrows(UnauthorizedActionException.class,
                () -> cabService.recordCabExit(33L, 1L, 99L));

        ContractorService contractorService = new ContractorService(
                contractorPassRepository, securityEventService, auditService);
        when(contractorPassRepository.findById(44L)).thenReturn(Optional.of(
                ContractorPass.builder().id(44L).communityId(2L).build()));
        assertThrows(UnauthorizedActionException.class,
                () -> contractorService.recordContractorGateEntry(44L, 1L, 1L, 99L));

        PatrolService patrolService = new PatrolService(
                patrolRouteRepository, patrolCheckpointRepository, patrolLogRepository);
        when(patrolRouteRepository.findById(77L)).thenReturn(Optional.of(
                PatrolRoute.builder().id(77L).communityId(2L).build()));
        assertThrows(UnauthorizedActionException.class,
                () -> patrolService.startPatrol(1L, 77L, 99L, "Guard"));

        IncidentService incidentService = new IncidentService(incidentRepository, updateRepository, messagingTemplate);
        when(incidentRepository.findById(66L)).thenReturn(Optional.of(
                SafetyIncident.builder().id(66L).communityId(2L).build()));
        assertThrows(UnauthorizedActionException.class,
                () -> incidentService.getIncidentUpdates(66L, 1L));

        ParkingViolationService parkingService = new ParkingViolationService(parkingViolationRepository);
        when(parkingViolationRepository.findById(99L)).thenReturn(Optional.of(
                ParkingViolation.builder().id(99L).communityId(2L).build()));
        assertThrows(UnauthorizedActionException.class,
                () -> parkingService.updateViolationStatus(99L, 1L, 50L, ViolationStatus.PAID, "done"));
    }

    @Test
    void spoofedHeaderCommunityIsRejectedForNonSuperAdmin() {
        CabService cabService = new CabService(cabLogRepository, securityEventService, auditService);
        CabController cabController = new CabController(cabService);
        UserPrincipal guardInComm1 = principal(5L, 1L, "SECURITY_GUARD");

        assertThrows(UnauthorizedActionException.class,
                () -> cabController.getActiveCabs(2L, guardInComm1));
        assertThrows(UnauthorizedActionException.class,
                () -> cabController.recordCabEntry(2L, guardInComm1, Map.of("vehicleNumber", "KA01")));
    }

    @Test
    void controllersCarryPreAuthorizeAnnotations() throws NoSuchMethodException {
        Method checkIn = VisitorController.class.getMethod("checkIn",
                Long.class, String.class, Long.class, String.class, UserPrincipal.class);
        assertNotNull(checkIn.getAnnotation(PreAuthorize.class));

        Method reviewWatchlist = WatchlistController.class.getMethod("reviewEntry",
                Long.class, UserPrincipal.class, Map.class);
        assertNotNull(reviewWatchlist.getAnnotation(PreAuthorize.class));

        Method createRule = SecurityRulesController.class.getMethod("createRule",
                Long.class, UserPrincipal.class, Map.class);
        assertNotNull(createRule.getAnnotation(PreAuthorize.class));
    }
}
