package com.booking.booking_service.repository;

import com.booking.booking_service.model.Refund;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RefundRepository extends JpaRepository<Refund, String> {
    List<Refund> findByBookingIdOrderByCreatedAtDesc(String bookingId);
}
