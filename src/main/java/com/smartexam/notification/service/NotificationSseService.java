
package com.smartexam.notification.service;

import com.smartexam.notification.dto.NotificationResponse;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Service
@Slf4j
public class NotificationSseService {

    private final ConcurrentHashMap<Long, Set<SseEmitter>> emitters =
            new ConcurrentHashMap<>();

    /**
     * Subscribe a user to real-time notifications.
     */
    public SseEmitter subscribe(Long userId) {

        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);

        emitters.computeIfAbsent(
                userId,
                key -> new CopyOnWriteArraySet<>()
        ).add(emitter);
        emitter.onCompletion(() -> removeEmitter(userId, emitter));
        emitter.onTimeout(() -> removeEmitter(userId, emitter));
        emitter.onError(error -> removeEmitter(userId, emitter));

        try {
            emitter.send(
                    SseEmitter.event()
                            .name("CONNECTED")
                            .data("Connected to SmartExam notifications")
            );
        } catch (IOException ex) {
            removeEmitter(userId, emitter);
        }
        log.info("SSE connection established for userId: {}", userId);
        return emitter;
    }

    /**
     * Send notification to all active connections of a user.
     */
    public void sendNotification(
            Long userId,
            NotificationResponse notification
    ) {
        Set<SseEmitter> userEmitters = emitters.get(userId);
        if (userEmitters == null || userEmitters.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : userEmitters) {
            try {
                emitter.send(
                        SseEmitter.event()
                                .name("NOTIFICATION")
                                .id(String.valueOf(notification.getId()))
                                .data(notification)
                );

            } catch (IOException | IllegalStateException ex) {
                removeEmitter(userId, emitter);

                log.warn(
                        "Unable to send notification to userId: {}",
                        userId
                );
            }
        }
    }

    /**
     * Remove disconnected SSE connections.
     */
    private void removeEmitter(
            Long userId,
            SseEmitter emitter
    ) {
        emitters.computeIfPresent(userId, (key, userEmitters) -> {
            userEmitters.remove(emitter);

            return userEmitters.isEmpty() ? null : userEmitters;
        });
        log.info("SSE connection removed for userId: {}", userId);
    }
}
