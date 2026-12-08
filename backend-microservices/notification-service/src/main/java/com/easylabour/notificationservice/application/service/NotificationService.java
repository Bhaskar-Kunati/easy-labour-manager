package com.easylabour.notificationservice.application.service;

import com.easylabour.common.event.BookingEvent;
import com.easylabour.common.event.PaymentEvent;
import com.easylabour.common.event.TrackingEvent;
import com.easylabour.notificationservice.domain.model.BookingContext;
import com.easylabour.notificationservice.domain.model.DeviceToken;
import com.easylabour.notificationservice.domain.model.Notification;
import com.easylabour.notificationservice.domain.repository.BookingContextRepository;
import com.easylabour.notificationservice.domain.repository.DeviceTokenRepository;
import com.easylabour.notificationservice.domain.repository.NotificationRepository;
import com.easylabour.notificationservice.infrastructure.fcm.FcmClient;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final BookingContextRepository bookingContextRepository;
    private final DeviceTokenRepository deviceTokenRepository;
    private final FcmClient fcmClient;

    @Transactional(readOnly = true)
    public List<Notification> getNotifications(String userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public Long getUnreadCount(String userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long id, String userId) {
        Notification notification = notificationRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        
        if (!notification.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied to notification");
        }

        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public void processBookingEvent(BookingEvent event) {
        if (event.getBookingId() == null || event.getStatus() == null) {
            return;
        }

        String eventType = event.getStatus();
        
        BookingContext context = bookingContextRepository.findByBookingId(event.getBookingId())
                .orElse(BookingContext.builder().bookingId(event.getBookingId()).build());
        context.setCustomerId(event.getCustomerId());
        context.setLabourId(event.getLabourId());
        bookingContextRepository.save(context);

        Optional<Notification> existing = notificationRepository.findByReferenceIdAndNotificationType(event.getBookingId(), eventType);
        if (existing.isPresent()) {
            return;
        }

        String title;
        String message;
        if ("BOOKING_CREATED".equalsIgnoreCase(eventType)) {
            title = "Booking Confirmation";
            message = "Your service booking (" + event.getServiceType() + ") has been successfully created.";
        } else if ("BOOKING_CANCELLED".equalsIgnoreCase(eventType)) {
            title = "Booking Cancelled";
            message = "Your service booking (" + event.getServiceType() + ") has been cancelled.";
        } else {
            title = "Booking Update";
            message = "Your booking status changed to " + eventType;
        }

        String userId = event.getCustomerId();
        Notification notification = Notification.builder()
                .userId(userId)
                .title(title)
                .message(message)
                .notificationType(eventType)
                .referenceType("BOOKING")
                .referenceId(event.getBookingId())
                .isRead(false)
                .build();

        notificationRepository.save(notification);
        dispatchPushToUser(userId, title, message);
    }

    @Transactional
    public void processPaymentEvent(PaymentEvent event) {
        if (event.getPaymentId() == null || event.getStatus() == null) {
            return;
        }

        String eventType = event.getStatus();
        Optional<Notification> existing = notificationRepository.findByReferenceIdAndNotificationType(event.getPaymentId(), eventType);
        if (existing.isPresent()) {
            return;
        }

        String userId = resolveUserIdForBooking(event.getBookingId());
        if (userId == null) {
            return;
        }

        String title;
        String message;
        if ("SUCCESS".equalsIgnoreCase(eventType) || "PAID".equalsIgnoreCase(eventType) || "PAYMENT_COMPLETED".equalsIgnoreCase(eventType)) {
            title = "Payment Successful";
            message = "Your payment of " + event.getAmount() + " was processed successfully.";
        } else if ("FAILED".equalsIgnoreCase(eventType) || "PAYMENT_FAILED".equalsIgnoreCase(eventType)) {
            title = "Payment Failed";
            message = "Your payment of " + event.getAmount() + " could not be processed.";
        } else {
            title = "Payment Update";
            message = "Payment status updated to " + eventType;
        }

        Notification notification = Notification.builder()
                .userId(userId)
                .title(title)
                .message(message)
                .notificationType(eventType)
                .referenceType("PAYMENT")
                .referenceId(event.getPaymentId())
                .isRead(false)
                .build();

        notificationRepository.save(notification);
        dispatchPushToUser(userId, title, message);
    }

    @Transactional
    public void processTrackingEvent(TrackingEvent event) {
        if (event.getBookingId() == null) {
            return;
        }

        String trackingUniqueId = event.getBookingId() + "_" + (event.getTimestamp() != null ? event.getTimestamp().toString() : System.currentTimeMillis());
        Optional<Notification> existing = notificationRepository.findByReferenceIdAndNotificationType(trackingUniqueId, "TRACKING_UPDATE");
        if (existing.isPresent()) {
            return;
        }

        String userId = resolveUserIdForBooking(event.getBookingId());
        if (userId == null) {
            return;
        }

        String title = "Worker Tracking Update";
        String message = "Worker location has been updated for your booking.";

        Notification notification = Notification.builder()
                .userId(userId)
                .title(title)
                .message(message)
                .notificationType("TRACKING_UPDATE")
                .referenceType("TRACKING")
                .referenceId(trackingUniqueId)
                .isRead(false)
                .build();

        notificationRepository.save(notification);
        dispatchPushToUser(userId, title, message);
    }

    private String resolveUserIdForBooking(String bookingId) {
        if (bookingId == null) return null;
        for (int i = 0; i < 20; i++) {
            Optional<BookingContext> context = bookingContextRepository.findByBookingId(bookingId);
            if (context.isPresent() && context.get().getCustomerId() != null) {
                return context.get().getCustomerId();
            }
            List<Notification> notifs = notificationRepository.findByReferenceId(bookingId);
            if (!notifs.isEmpty()) {
                return notifs.get(0).getUserId();
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return null;
    }

    private void dispatchPushToUser(String userId, String title, String message) {
        try {
            List<DeviceToken> tokens = deviceTokenRepository.findByUserId(userId);
            for (DeviceToken token : tokens) {
                fcmClient.sendPushNotification(token.getToken(), title, message);
            }
        } catch (Exception e) {
            // Non-fatal push dispatch failure
        }
    }

    @Transactional
    public void saveNotification(Notification notification) {
        notificationRepository.save(notification);
    }
}
