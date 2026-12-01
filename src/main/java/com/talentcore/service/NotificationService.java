package com.talentcore.service;

import com.talentcore.dto.NotificationResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface NotificationService {
    NotificationResponse sendNotification(Long userId, Long companyId, String title, String message, String type, String linkUrl);
    List<NotificationResponse> getRecentNotifications(Long userId);
    long getUnreadCount(Long userId);
    void markAsRead(Long notificationId, Long userId);
    void markAllAsRead(Long userId);
}
