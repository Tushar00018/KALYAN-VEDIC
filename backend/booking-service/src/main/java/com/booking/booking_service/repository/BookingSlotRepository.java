package com.booking.booking_service.repository;

import com.booking.booking_service.model.BookingSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingSlotRepository extends JpaRepository<BookingSlot, String> {

    Optional<BookingSlot> findByBookingId(String bookingId);

    @Query("""
            SELECT s FROM BookingSlot s
            WHERE s.hallId = :hallId
              AND s.eventDate = :eventDate
              AND (s.status = com.booking.booking_service.enums.SlotStatus.BOOKED
                   OR (s.status = com.booking.booking_service.enums.SlotStatus.HELD AND s.expiresAt > :now))
            ORDER BY s.startTime ASC
            """)
    List<BookingSlot> findActiveSlotsForHallAndDate(
            @Param("hallId") String hallId,
            @Param("eventDate") LocalDate eventDate,
            @Param("now") Instant now
    );

    @Query("""
            SELECT s FROM BookingSlot s
            WHERE s.hallId = :hallId
              AND s.eventDate = :eventDate
              AND s.startTime < :endTime
              AND s.endTime > :startTime
              AND (s.status = com.booking.booking_service.enums.SlotStatus.BOOKED
                   OR (s.status = com.booking.booking_service.enums.SlotStatus.HELD AND s.expiresAt > :now))
            """)
    List<BookingSlot> findOverlappingActiveSlots(
            @Param("hallId") String hallId,
            @Param("eventDate") LocalDate eventDate,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("now") Instant now
    );
}
