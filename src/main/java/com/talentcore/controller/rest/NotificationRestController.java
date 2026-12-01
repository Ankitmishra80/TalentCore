package com.talentcore.controller.rest;

import com.talentcore.dto.response.ApiResponse;
import com.talentcore.dto.NotificationResponse;
import com.talentcore.entity.User;
import com.talentcore.repository.UserRepository;
import com.talentcore.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationRestController {

    private final NotificationService notificationService;
    private final UserRepository userRepository;

    @GetMapping("/recent")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getRecent(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) return ResponseEntity.ok(ApiResponse.success("No user", List.of()));
        User user = userRepository.findByUsername(userDetails.getUsername()).orElse(null);
        if (user == null) return ResponseEntity.ok(ApiResponse.success("User not found", List.of()));
        return ResponseEntity.ok(ApiResponse.success("Notifications fetched", notificationService.getRecentNotifications(user.getId())));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Long>> getUnreadCount(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) return ResponseEntity.ok(ApiResponse.success("No user", 0L));
        User user = userRepository.findByUsername(userDetails.getUsername()).orElse(null);
        if (user == null) return ResponseEntity.ok(ApiResponse.success("User not found", 0L));
        return ResponseEntity.ok(ApiResponse.success("Unread count fetched", notificationService.getUnreadCount(user.getId())));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markAsRead(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails != null) {
            userRepository.findByUsername(userDetails.getUsername())
                    .ifPresent(u -> notificationService.markAsRead(id, u.getId()));
        }
        return ResponseEntity.ok(ApiResponse.success("Marked as read", null));
    }

    @PostMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails != null) {
            userRepository.findByUsername(userDetails.getUsername())
                    .ifPresent(u -> notificationService.markAllAsRead(u.getId()));
        }
        return ResponseEntity.ok(ApiResponse.success("All marked as read", null));
    }
}
