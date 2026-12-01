package com.talentcore.controller.mvc;

import com.talentcore.dto.response.PageResponse;
import com.talentcore.dto.UserResponse;
import com.talentcore.entity.User;
import com.talentcore.repository.CompanyRepository;
import com.talentcore.repository.EmployeeRepository;
import com.talentcore.repository.RoleRepository;
import com.talentcore.repository.UserRepository;
import com.talentcore.security.CustomUserDetails;
import com.talentcore.service.AnnouncementService;
import com.talentcore.service.AuditLogService;
import com.talentcore.service.NotificationService;
import com.talentcore.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

@Controller
@RequiredArgsConstructor
public class AdminOperationsMvcController {

    private final UserService userService;
    private final NotificationService notificationService;
    private final AnnouncementService announcementService;
    private final AuditLogService auditLogService;
    private final CompanyRepository companyRepository;
    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;

    // ==================== USER MANAGEMENT ====================
    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'COMPANY_ADMIN', 'HR_ADMIN')")
    public String listUsers(@RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size,
                            @RequestParam(required = false) Long companyId,
                            @RequestParam(required = false) String search,
                            @AuthenticationPrincipal CustomUserDetails userDetails,
                            Model model) {
        Long targetCompanyId = (companyId != null) ? companyId : (userDetails != null ? userDetails.getCompanyId() : 1L);
        PageResponse<UserResponse> users = userService.getAllUsers(targetCompanyId, search, PageRequest.of(page, size));
        model.addAttribute("users", users);
        model.addAttribute("companies", companyRepository.findAll());
        model.addAttribute("roles", roleRepository.findAll());
        model.addAttribute("activePage", "users");
        return "user/list";
    }

    @PostMapping("/users/{id}/toggle-status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'COMPANY_ADMIN')")
    public String toggleUserStatus(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirectAttributes) {
        userService.toggleUserStatus(id, active);
        redirectAttributes.addFlashAttribute("successMessage", "User status updated successfully");
        return "redirect:/users";
    }

    @PostMapping("/users/{id}/reset-password")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'COMPANY_ADMIN')")
    public String resetPassword(@PathVariable Long id, @RequestParam String newPassword, RedirectAttributes redirectAttributes) {
        userService.resetPassword(id, newPassword);
        redirectAttributes.addFlashAttribute("successMessage", "Password reset successfully");
        return "redirect:/users";
    }

    // ==================== ANNOUNCEMENTS ====================
    @GetMapping("/announcements")
    public String listAnnouncements(@RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size,
                                    @AuthenticationPrincipal CustomUserDetails userDetails,
                                    Model model) {
        Long companyId = userDetails != null ? userDetails.getCompanyId() : 1L;
        model.addAttribute("announcements", announcementService.getAnnouncements(companyId, PageRequest.of(page, size)));
        model.addAttribute("activePage", "announcements");
        return "announcement/list";
    }

    @PostMapping("/announcements/create")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'COMPANY_ADMIN', 'HR_ADMIN')")
    public String createAnnouncement(@RequestParam String title,
                                     @RequestParam String content,
                                     @RequestParam(defaultValue = "NORMAL") String priority,
                                     @AuthenticationPrincipal CustomUserDetails userDetails,
                                     RedirectAttributes redirectAttributes) {
        Long companyId = userDetails != null ? userDetails.getCompanyId() : 1L;
        Long userId = userDetails != null ? userDetails.getId() : 1L;
        announcementService.createAnnouncement(companyId, null, null, title, content, priority, LocalDateTime.now().plusDays(30), userId);
        redirectAttributes.addFlashAttribute("successMessage", "Announcement published successfully");
        return "redirect:/announcements";
    }

    // ==================== AUDIT LOGS ====================
    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'COMPANY_ADMIN')")
    public String viewAuditLogs(@RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "20") int size,
                                @RequestParam(required = false) String module,
                                @RequestParam(required = false) String action,
                                @AuthenticationPrincipal CustomUserDetails userDetails,
                                Model model) {
        Long companyId = userDetails != null ? userDetails.getCompanyId() : null;
        model.addAttribute("logs", auditLogService.getAuditLogs(companyId, module, action, PageRequest.of(page, size)));
        model.addAttribute("activePage", "audit_logs");
        return "audit/list";
    }

    // ==================== NOTIFICATIONS ====================
    @GetMapping("/notifications")
    public String viewNotifications(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        Long userId = userDetails != null ? userDetails.getId() : 1L;
        model.addAttribute("notifications", notificationService.getRecentNotifications(userId));
        model.addAttribute("activePage", "notifications");
        return "notification/list";
    }

    @PostMapping("/notifications/mark-all-read")
    public String markAllNotificationsRead(@AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails != null ? userDetails.getId() : 1L;
        notificationService.markAllAsRead(userId);
        return "redirect:/notifications";
    }
}
