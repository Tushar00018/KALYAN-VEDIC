package com.common.common_module.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingEvent {
    private String eventId;
    private BookingEventType eventType;
    private String bookingId;
    private String bookingReference;
    private String userId;
    private String userEmail;
    private String userName;
    private String hallId;
    private String hallName;
    private LocalDate eventDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private BigDecimal totalAmount;
    private BigDecimal refundAmount;
    private String currency;
    private String reason;
    private Instant occurredAt;
}
