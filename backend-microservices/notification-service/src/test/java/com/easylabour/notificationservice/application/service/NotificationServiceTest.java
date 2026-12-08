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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationServiceTest {

    private NotificationRepository notificationRepository;
    private BookingContextRepository bookingContextRepository;
    private DeviceTokenRepository deviceTokenRepository;
    private FcmClient fcmClient;
    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(NotificationRepository.class);
        bookingContextRepository = mock(BookingContextRepository.class);
        deviceTokenRepository = mock(DeviceTokenRepository.class);
        fcmClient = mock(FcmClient.class);
        notificationService = new NotificationService(notificationRepository, bookingContextRepository, deviceTokenRepository, fcmClient);
    }

    @Test
    void testGetNotifications() {
        Notification n = Notification.builder().id(1L).userId("+1234567890").title("Test").message("Msg").isRead(false).build();
        when(notificationRepository.findByUserIdOrderByCreatedAtDesc("+1234567890")).thenReturn(List.of(n));

        List<Notification> result = notificationService.getNotifications("+1234567890");
        assertEquals(1, result.size());
        assertEquals("Test", result.get(0).getTitle());
    }

    @Test
    void testGetUnreadCount() {
        when(notificationRepository.countByUserIdAndIsReadFalse("+1234567890")).thenReturn(3L);

        Long count = notificationService.getUnreadCount("+1234567890");
        assertEquals(3L, count);
    }

    @Test
    void testMarkAsReadSuccess() {
        Notification n = Notification.builder().id(1L).userId("+1234567890").isRead(false).build();
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(n));

        notificationService.markAsRead(1L, "+1234567890");

        assertTrue(n.getIsRead());
        verify(notificationRepository).save(n);
    }

    @Test
    void testMarkAsReadForbidden() {
        Notification n = Notification.builder().id(1L).userId("+0987654321").isRead(false).build();
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(n));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> {
            notificationService.markAsRead(1L, "+1234567890");
        });
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void testProcessBookingEventCreated() {
        BookingEvent event = new BookingEvent();
        event.setBookingId("b-100");
        event.setStatus("BOOKING_CREATED");
        event.setServiceType("Plumbing");
        event.setCustomerId("+1234567890");

        when(bookingContextRepository.findByBookingId("b-100")).thenReturn(Optional.empty());
        when(notificationRepository.findByReferenceIdAndNotificationType("b-100", "BOOKING_CREATED"))
                .thenReturn(Optional.empty());
        when(deviceTokenRepository.findByUserId("+1234567890"))
                .thenReturn(List.of(DeviceToken.builder().token("fcm-token-1").build()));

        notificationService.processBookingEvent(event);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();
        assertEquals("+1234567890", saved.getUserId());
        assertEquals("Booking Confirmation", saved.getTitle());
        assertEquals("BOOKING_CREATED", saved.getNotificationType());
        assertEquals("b-100", saved.getReferenceId());
        verify(fcmClient).sendPushNotification("fcm-token-1", "Booking Confirmation", "Your service booking (Plumbing) has been successfully created.");
    }

    @Test
    void testProcessPaymentEventSuccess() {
        PaymentEvent event = new PaymentEvent();
        event.setPaymentId("p-100");
        event.setBookingId("b-100");
        event.setStatus("SUCCESS");
        event.setAmount(BigDecimal.valueOf(500));

        when(notificationRepository.findByReferenceIdAndNotificationType("p-100", "SUCCESS"))
                .thenReturn(Optional.empty());
        when(bookingContextRepository.findByBookingId("b-100"))
                .thenReturn(Optional.of(BookingContext.builder().customerId("+1234567890").build()));
        when(deviceTokenRepository.findByUserId("+1234567890"))
                .thenReturn(List.of(DeviceToken.builder().token("fcm-token-1").build()));

        notificationService.processPaymentEvent(event);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();
        assertEquals("+1234567890", saved.getUserId());
        assertEquals("Payment Successful", saved.getTitle());
        assertEquals("PAYMENT", saved.getReferenceType());
        verify(fcmClient).sendPushNotification("fcm-token-1", "Payment Successful", "Your payment of 500 was processed successfully.");
    }

    @Test
    void testProcessTrackingEventAllowsMultipleDistinctUpdates() {
        TrackingEvent event1 = new TrackingEvent();
        event1.setBookingId("b-100");
        event1.setTimestamp(java.time.LocalDateTime.of(2026, 11, 28, 10, 0));

        TrackingEvent event2 = new TrackingEvent();
        event2.setBookingId("b-100");
        event2.setTimestamp(java.time.LocalDateTime.of(2026, 11, 28, 10, 5));

        when(bookingContextRepository.findByBookingId("b-100"))
                .thenReturn(Optional.of(BookingContext.builder().customerId("+1234567890").build()));
        when(notificationRepository.findByReferenceIdAndNotificationType(any(), eq("TRACKING_UPDATE")))
                .thenReturn(Optional.empty());
        when(deviceTokenRepository.findByUserId("+1234567890"))
                .thenReturn(List.of(DeviceToken.builder().token("fcm-token-1").build()));

        notificationService.processTrackingEvent(event1);
        notificationService.processTrackingEvent(event2);

        // Verify save was called twice for two distinct tracking events
        verify(notificationRepository, times(2)).save(any(Notification.class));
    }
}
