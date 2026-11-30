package com.notification.notification_service.service;

import com.common.common_module.events.BookingEvent;
import com.common.common_module.exception.ForbiddenException;
import com.common.common_module.exception.ResourceNotFoundException;
import com.common.common_module.response.PagedResponse;
import com.notification.notification_service.model.Notification;
import com.notification.notification_service.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public void processBookingEvent(BookingEvent event) {
        if (event == null || event.getEventId() == null || event.getUserId() == null) {
            log.warn("Ignoring malformed BookingEvent: {}", event);
            return;
        }
        // Idempotent consumer check prevents duplicate notifications on Kafka redelivery
        if (notificationRepository.existsByEventId(event.getEventId())) {
            log.info("Skipping duplicate BookingEvent eventId={}", event.getEventId());
            return;
        }

        String title = buildTitle(event);
        String message = buildMessage(event);

        Notification notification = Notification.builder()
                .eventId(event.getEventId())
                .userId(event.getUserId())
                .title(title)
                .message(message)
                .type(event.getEventType() != null ? event.getEventType().name() : "INFO")
                .referenceId(event.getBookingId())
                .bookingReference(event.getBookingReference())
                .read(false)
                .build();

        notificationRepository.save(notification);
        log.info("Saved notification for userId={}, eventType={}, ref={}",
                event.getUserId(), event.getEventType(), event.getBookingReference());
    }

    public PagedResponse<Notification> getUserNotifications(String userId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Page<Notification> pageData = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(safePage, safeSize));
        return PagedResponse.<Notification>builder()
                .content(pageData.getContent())
                .page(pageData.getNumber())
                .size(pageData.getSize())
                .totalElements(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .first(pageData.isFirst())
                .last(pageData.isLast())
                .build();
    }

    public long getUnreadCount(String userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    public Notification markAsRead(String notificationId, String userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("NOTIFICATION_NOT_FOUND", "Notification not found"));
        if (!notification.getUserId().equals(userId)) {
            throw new ForbiddenException("Cannot access another user's notification");
        }
        if (!notification.isRead()) {
            notification.setRead(true);
            notification = notificationRepository.save(notification);
        }
        return notification;
    }

    public int markAllAsRead(String userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndReadFalse(userId);
        if (unread.isEmpty()) {
            return 0;
        }
        unread.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unread);
        return unread.size();
    }

    private String buildTitle(BookingEvent event) {
        if (event.getEventType() == null) {
            return "Booking Update";
        }
        return switch (event.getEventType()) {
            case BOOKING_CREATED -> "Reservation Hold Created";
            case BOOKING_CONFIRMED -> "Booking Confirmed!";
            case PAYMENT_FAILED -> "Payment Action Required";
            case BOOKING_CANCELLED -> "Booking Cancelled";
            case BOOKING_EXPIRED -> "Reservation Hold Expired";
            case REFUND_PROCESSED -> "Refund Processed";
        };
    }

    private String buildMessage(BookingEvent event) {
        String hall = event.getHallName() != null ? event.getHallName() : "your convention hall";
        String ref = event.getBookingReference() != null ? event.getBookingReference() : event.getBookingId();
        String dateSlot = event.getEventDate() + " (" + event.getStartTime() + " - " + event.getEndTime() + ")";
        if (event.getEventType() == null) {
            return "Update on booking " + ref;
        }
        return switch (event.getEventType()) {
            case BOOKING_CREATED -> "Your slot at " + hall + " on " + dateSlot + " is held for 15 minutes. Complete payment to confirm (" + ref + ").";
            case BOOKING_CONFIRMED -> "Congratulations! Your booking " + ref + " for " + hall + " on " + dateSlot + " is confirmed.";
            case PAYMENT_FAILED -> "Payment could not be completed for booking " + ref + ". Retry before your hold expires.";
            case BOOKING_CANCELLED -> "Booking " + ref + " for " + hall + " has been cancelled and the slot has been released.";
            case BOOKING_EXPIRED -> "Your temporary hold for " + hall + " (" + ref + ") expired because payment was not completed in time.";
            case REFUND_PROCESSED -> "A refund of INR " + event.getRefundAmount() + " has been processed for booking " + ref + ".";
        };
    }
}
