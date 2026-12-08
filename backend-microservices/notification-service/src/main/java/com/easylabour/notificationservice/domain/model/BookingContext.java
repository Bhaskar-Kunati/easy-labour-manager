package com.easylabour.notificationservice.domain.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "booking_contexts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingContext {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String bookingId;

    @Column(nullable = false)
    private String customerId;

    private String labourId;
}
