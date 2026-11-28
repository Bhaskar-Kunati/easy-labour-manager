package com.easylabour.notificationservice.application.service;

import com.easylabour.common.event.BookingEvent;
import com.easylabour.notificationservice.domain.model.Notification;
import com.easylabour.notificationservice.domain.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationServiceTest {

    private NotificationRepository notificationRepository;
    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(NotificationRepository.class);
        notificationService = new NotificationService(notificationRepository);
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

        when(notificationRepository.findByReferenceIdAndNotificationType("b-100", "BOOKING_CREATED"))
                .thenReturn(Optional.empty());

        notificationService.processBookingEvent(event);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();
        assertEquals("+1234567890", saved.getUserId());
        assertEquals("Booking Confirmation", saved.getTitle());
        assertEquals("BOOKING_CREATED", saved.getNotificationType());
        assertEquals("b-100", saved.getReferenceId());
    }

    @Test
    void testProcessBookingEventIdempotency() {
        BookingEvent event = new BookingEvent();
        event.setBookingId("b-100");
        event.setStatus("BOOKING_CREATED");
        event.setCustomerId("+1234567890");

        when(notificationRepository.findByReferenceIdAndNotificationType("b-100", "BOOKING_CREATED"))
                .thenReturn(Optional.of(new Notification()));

        notificationService.processBookingEvent(event);

        verify(notificationRepository, never()).save(any());
    }
}
