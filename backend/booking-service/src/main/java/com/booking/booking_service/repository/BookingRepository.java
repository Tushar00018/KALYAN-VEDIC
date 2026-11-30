package com.booking.booking_service.repository;

import com.booking.booking_service.enums.BookingStatus;
import com.booking.booking_service.model.Booking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, String> {

    Optional<Booking> findByIdempotencyKey(String idempotencyKey);

    Optional<Booking> findByBookingReference(String bookingReference);

    Page<Booking> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);

    Page<Booking> findByUserIdAndStatusOrderByCreatedAtDesc(String userId, BookingStatus status, Pageable pageable);

    Page<Booking> findByHallIdOrderByEventDateDescStartTimeAsc(String hallId, Pageable pageable);

    @Query("SELECT b FROM Booking b WHERE b.status IN :statuses AND b.expiresAt <= :now")
    List<Booking> findExpiredHolds(@Param("statuses") List<BookingStatus> statuses, @Param("now") Instant now);
}
