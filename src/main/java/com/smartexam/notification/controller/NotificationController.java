
package com.smartexam.notification.controller;

import com.smartexam.notification.dto.NotificationRequest;
import com.smartexam.notification.dto.NotificationResponse;
import com.smartexam.notification.service.NotificationService;
import com.smartexam.user.entity.User;
import com.smartexam.user.repository.UserRepository;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final UserRepository userRepository;

    /**
     * Create notification.
     * Intended for trusted internal application workflows.
     */
//    @PostMapping
//    public ResponseEntity<NotificationResponse> createNotification(
//            @Valid @RequestBody NotificationRequest request) {
//
//        NotificationResponse response =
//                notificationService.createNotification(request);
//
//        return ResponseEntity.status(HttpStatus.CREATED).body(response);
//    }

    /**
     * Get all notifications for authenticated user.
     */
    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> getUserNotifications(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Long userId = getAuthenticatedUserId(authentication);
        validatePagination(page, size);

        Pageable pageable = PageRequest.of(page, size);

        return ResponseEntity.ok(
                notificationService.getUserNotifications(userId, pageable)
        );
    }

    /**
     * Get unread notifications.
     */
    @GetMapping("/unread")
    public ResponseEntity<Page<NotificationResponse>> getUnreadNotifications(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Long userId = getAuthenticatedUserId(authentication);
        validatePagination(page, size);

        Pageable pageable = PageRequest.of(page, size);

        return ResponseEntity.ok(
                notificationService.getUnreadNotifications(userId, pageable)
        );
    }

    /**
     * Get unread notification count.
     */
    @GetMapping("/unread-count")
    public ResponseEntity<Long> getUnreadCount(
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(
                notificationService.getUnreadCount(userId)
        );
    }

    /**
     * Mark one notification as read.
     */
    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable Long notificationId,
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        return ResponseEntity.ok(
                notificationService.markAsRead(notificationId, userId)
        );
    }

    /**
     * Mark all notifications as read.
     */
    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead(
            Authentication authentication) {

        Long userId = getAuthenticatedUserId(authentication);

        notificationService.markAllAsRead(userId);

        return ResponseEntity.noContent().build();
    }

    private Long getAuthenticatedUserId(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof
                org.springframework.security.authentication.AnonymousAuthenticationToken) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"
                ));

        return user.getId();
    }

    private void validatePagination(int page, int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page must be non-negative and size must be between 1 and 100"
            );
        }
    }
}
