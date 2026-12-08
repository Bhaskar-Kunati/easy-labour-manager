package com.easylabour.notificationservice.infrastructure.kafka;

import com.easylabour.common.event.BookingEvent;
import com.easylabour.common.event.PaymentEvent;
import com.easylabour.common.event.TrackingEvent;
import com.easylabour.notificationservice.domain.model.Notification;
import com.easylabour.notificationservice.domain.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = {"booking-events", "payment-events", "tracking-events"})
@DirtiesContext
@ActiveProfiles("test")
public class NotificationKafkaIntegrationTest {

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    void testKafkaEventConsumptionAndNotificationPersistence() throws Exception {
        String bookingId = "int-test-booking-1";

        // 1. Send BookingEvent
        BookingEvent bookingEvent = BookingEvent.builder()
                .bookingId(bookingId)
                .customerId("+1234567890")
                .serviceType("Cleaning")
                .status("BOOKING_CREATED")
                .timestamp(LocalDateTime.now())
                .build();

        kafkaTemplate.send("booking-events", bookingId, bookingEvent);

        // Wait for booking notification & context to be processed
        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            List<Notification> notifs = notificationRepository.findByReferenceId(bookingId);
            assertFalse(notifs.isEmpty());
        });

        Thread.sleep(500); // ensure transaction visibility

        // 2. Send PaymentEvent
        PaymentEvent paymentEvent = PaymentEvent.builder()
                .paymentId("int-test-pay-1")
                .bookingId(bookingId)
                .amount(BigDecimal.valueOf(250))
                .status("SUCCESS")
                .timestamp(LocalDateTime.now())
                .build();

        kafkaTemplate.send("payment-events", bookingId, paymentEvent);

        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            List<Notification> notifs = notificationRepository.findByReferenceId("int-test-pay-1");
            assertFalse(notifs.isEmpty());
        });

        // 3. Send TrackingEvent
        TrackingEvent trackingEvent = TrackingEvent.builder()
                .bookingId(bookingId)
                .latitude(12.97)
                .longitude(77.59)
                .timestamp(LocalDateTime.now())
                .build();

        kafkaTemplate.send("tracking-events", bookingId, trackingEvent);

        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            List<Notification> notifs = notificationRepository.findByReferenceId(bookingId + "_" + trackingEvent.getTimestamp());
            assertFalse(notifs.isEmpty());
        });
    }
}
