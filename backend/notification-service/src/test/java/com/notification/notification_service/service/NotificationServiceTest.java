package com.notification.notification_service.service;

import com.common.common_module.events.BookingEvent;
import com.common.common_module.events.BookingEventType;
import com.common.common_module.exception.ForbiddenException;
import com.notification.notification_service.model.Notification;
import com.notification.notification_service.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(notificationRepository);
    }

    @Test
    void processBookingEventShouldDeduplicateByEventId() {
        BookingEvent event = BookingEvent.builder()
                .eventId("evt-123")
                .eventType(BookingEventType.BOOKING_CONFIRMED)
                .bookingId("b-1")
                .bookingReference("KV-20261215-ABC")
                .userId("u-1")
                .hallName("Kalyan Mandapam")
                .eventDate(LocalDate.of(2026, 12, 15))
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(14, 0))
                .totalAmount(new BigDecimal("20000"))
                .build();

        when(notificationRepository.existsByEventId("evt-123")).thenReturn(false).thenReturn(true);

        notificationService.processBookingEvent(event);
        notificationService.processBookingEvent(event); // Redelivered duplicate

        verify(notificationRepository, times(1)).save(any(Notification.class));
    }

    @Test
    void markAsReadShouldEnforceOwnership() {
        Notification notification = Notification.builder()
                .id("n-1")
                .userId("owner-1")
                .read(false)
                .build();

        when(notificationRepository.findById("n-1")).thenReturn(Optional.of(notification));

        assertThrows(ForbiddenException.class, () -> notificationService.markAsRead("n-1", "other-user"));
    }
}
