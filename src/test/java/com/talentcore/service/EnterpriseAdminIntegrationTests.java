package com.talentcore.service;

import com.talentcore.dto.AnnouncementResponse;
import com.talentcore.dto.DashboardStatsResponse;
import com.talentcore.dto.NotificationResponse;
import com.talentcore.dto.UserCreateRequest;
import com.talentcore.dto.UserResponse;
import com.talentcore.entity.Company;
import com.talentcore.entity.Role;
import com.talentcore.repository.CompanyRepository;
import com.talentcore.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class EnterpriseAdminIntegrationTests {

    @Autowired
    private UserService userService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private AnnouncementService announcementService;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Test
    void testUserManagementLifecycleAndAudit() {
        Company comp = companyRepository.save(Company.builder().code("USR-CO").name("User Corp").build());
        Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElseGet(() -> roleRepository.save(new Role(null, "ROLE_ADMIN", "Admin")));

        // 1. Create User
        UserResponse user = userService.createUser(UserCreateRequest.builder()
                .companyId(comp.getId())
                .username("test_officer")
                .email("officer@usercorp.com")
                .fullName("Security Officer")
                .password("Secured@123")
                .roleIds(Set.of(adminRole.getId()))
                .build());

        assertNotNull(user.getId());
        assertEquals("test_officer", user.getUsername());
        assertTrue(user.getIsActive());

        // 2. Status toggle
        userService.toggleUserStatus(user.getId(), false);
        UserResponse updated = userService.getUserById(user.getId());
        assertFalse(updated.getIsActive());
        assertEquals("DEACTIVATED", updated.getAccountStatus());

        // 3. Password reset
        userService.resetPassword(user.getId(), "NewSecured@456");

        // 4. Audit Log Verification
        var logs = auditLogService.getAuditLogs(comp.getId(), "USER", null, org.springframework.data.domain.PageRequest.of(0, 10));
        assertTrue(logs.getTotalElements() >= 2);
    }

    @Test
    void testNotificationsAndAnnouncements() {
        Company comp = companyRepository.save(Company.builder().code("NOTIF-CO").name("Notif Corp").build());
        UserResponse user = userService.createUser(UserCreateRequest.builder()
                .companyId(comp.getId())
                .username("notif_user")
                .email("notif@test.com")
                .fullName("Notif Recipient")
                .password("Password@123")
                .build());

        // In-app Notification
        NotificationResponse n = notificationService.sendNotification(user.getId(), comp.getId(),
                "Leave Approved", "Your sick leave was approved", "LEAVE_APPROVAL", "/leaves");
        assertNotNull(n.getId());
        assertEquals(1, notificationService.getUnreadCount(user.getId()));

        notificationService.markAsRead(n.getId(), user.getId());
        assertEquals(0, notificationService.getUnreadCount(user.getId()));

        // Announcement
        AnnouncementResponse ann = announcementService.createAnnouncement(comp.getId(), null, null,
                "Company Townhall", "Annual review tomorrow", "HIGH", LocalDateTime.now().plusDays(5), user.getId());
        assertNotNull(ann.getId());

        List<AnnouncementResponse> active = announcementService.getActiveAnnouncementsForUser(comp.getId(), null);
        assertFalse(active.isEmpty());
    }

    @Test
    void testDashboardStatistics() {
        Company comp = companyRepository.save(Company.builder().code("DASH-CO").name("Dashboard Corp").build());
        DashboardStatsResponse stats = dashboardService.getDashboardStats(comp.getId(), null, "admin");

        assertNotNull(stats);
        assertTrue(stats.getTotalEmployees() >= 0);
        assertTrue(stats.getTotalBranches() >= 0);
    }
}
