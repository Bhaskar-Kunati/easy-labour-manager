package com.easylabour.notificationservice.web.controller;

import com.easylabour.notificationservice.domain.Announcement;
import com.easylabour.notificationservice.domain.model.DeviceToken;
import com.easylabour.notificationservice.domain.model.Notification;
import com.easylabour.notificationservice.infrastructure.persistence.AnnouncementRepository;
import com.easylabour.notificationservice.domain.repository.DeviceTokenRepository;
import com.easylabour.notificationservice.domain.repository.NotificationRepository;
import com.easylabour.notificationservice.infrastructure.fcm.FcmClient;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/announcements")
@RequiredArgsConstructor
public class AdminAnnouncementController {

    private final AnnouncementRepository announcementRepository;
    private final DeviceTokenRepository deviceTokenRepository;
    private final NotificationRepository notificationRepository;
    private final FcmClient fcmClient;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<Announcement> createAnnouncement(@RequestBody AnnouncementRequest request) {
        if (request.getTitle() == null || request.getTitle().isBlank() ||
            request.getMessage() == null || request.getMessage().isBlank() ||
            request.getTargetGroup() == null || request.getTargetGroup().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title, message, and targetGroup are required");
        }

        String targetGroup = request.getTargetGroup().toUpperCase();
        if (!targetGroup.equals("ALL") && !targetGroup.equals("CUSTOMERS") && !targetGroup.equals("WORKERS")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid targetGroup. Must be ALL, CUSTOMERS, or WORKERS");
        }

        String adminId = SecurityContextHolder.getContext().getAuthentication().getName();

        Announcement announcement = Announcement.builder()
                .adminId(adminId)
                .title(request.getTitle())
                .message(request.getMessage())
                .targetGroup(targetGroup)
                .build();

        Announcement saved = announcementRepository.save(announcement);

        // Fetch device tokens to dispatch push notifications and in-app notifications
        List<DeviceToken> tokens = deviceTokenRepository.findAll();
        for (DeviceToken dt : tokens) {
            // Save in-app notification
            Notification notification = Notification.builder()
                    .userId(dt.getUserId())
                    .title(request.getTitle())
                    .message(request.getMessage())
                    .notificationType("ANNOUNCEMENT")
                    .referenceType("ANNOUNCEMENT")
                    .referenceId(String.valueOf(saved.getId()))
                    .isRead(false)
                    .build();
            notificationRepository.save(notification);

            // Send FCM push notification
            fcmClient.sendPushNotification(dt.getToken(), request.getTitle(), request.getMessage());
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @Data
    public static class AnnouncementRequest {
        private String title;
        private String message;
        private String targetGroup;
    }
}
