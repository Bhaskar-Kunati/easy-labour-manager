package com.easylabour.notificationservice.domain.repository;

import com.easylabour.notificationservice.domain.model.BookingContext;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BookingContextRepository extends JpaRepository<BookingContext, Long> {
    Optional<BookingContext> findByBookingId(String bookingId);
}
