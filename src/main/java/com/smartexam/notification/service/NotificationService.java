
package com.smartexam.notification.service;

import com.smartexam.notification.dto.NotificationRequest;
import com.smartexam.notification.dto.NotificationResponse;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    NotificationResponse createNotificationForUser(
            Long userId,
            NotificationRequest request
    );

    Page<NotificationResponse> getUserNotifications(
            Long userId,
            Pageable pageable
    );

    Page<NotificationResponse> getUnreadNotifications(
            Long userId,
            Pageable pageable
    );

    long getUnreadCount(Long userId);

    NotificationResponse markAsRead(Long notificationId, Long userId);

    void markAllAsRead(Long userId);
}
