package com.booking.booking_service.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/**
 * Coarse-grained lock anchor per (hallId, eventDate) to prevent phantom reads
 * when two concurrent transactions attempt to book overlapping hourly slots
 * on a date with no prior rows in booking_slots.
 */
@Entity
@Table(name = "hall_day_schedules", uniqueConstraints = {
        @UniqueConstraint(name = "uk_hall_day", columnNames = {"hall_id", "event_date"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class HallDaySchedule {

    @Id
    @Column(length = 128)
    private String id;

    @Column(name = "hall_id", nullable = false, length = 64)
    private String hallId;

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    public static String keyFor(String hallId, LocalDate eventDate) {
        return hallId + "::" + eventDate;
    }
}
