package com.booking.booking_service.domain;

import com.booking.booking_service.enums.BookingStatus;
import com.common.common_module.exception.ConflictException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Enforces legal booking lifecycle state transitions using the State Pattern.
 */
@Component
public class BookingStateMachine {

    private static final Map<BookingStatus, Set<BookingStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(BookingStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(BookingStatus.PENDING_PAYMENT, EnumSet.of(
                BookingStatus.CONFIRMED,
                BookingStatus.PAYMENT_FAILED,
                BookingStatus.EXPIRED,
                BookingStatus.CANCELLED
        ));
        ALLOWED_TRANSITIONS.put(BookingStatus.PAYMENT_FAILED, EnumSet.of(
                BookingStatus.PENDING_PAYMENT,
                BookingStatus.CONFIRMED,
                BookingStatus.EXPIRED,
                BookingStatus.CANCELLED
        ));
        ALLOWED_TRANSITIONS.put(BookingStatus.CONFIRMED, EnumSet.of(
                BookingStatus.CANCELLED,
                BookingStatus.REFUND_INITIATED
        ));
        ALLOWED_TRANSITIONS.put(BookingStatus.CANCELLED, EnumSet.of(
                BookingStatus.REFUND_INITIATED,
                BookingStatus.REFUNDED
        ));
        ALLOWED_TRANSITIONS.put(BookingStatus.REFUND_INITIATED, EnumSet.of(
                BookingStatus.REFUNDED
        ));
        ALLOWED_TRANSITIONS.put(BookingStatus.EXPIRED, EnumSet.noneOf(BookingStatus.class));
        ALLOWED_TRANSITIONS.put(BookingStatus.REFUNDED, EnumSet.noneOf(BookingStatus.class));
    }

    public boolean canTransition(BookingStatus current, BookingStatus target) {
        if (current == null || target == null) {
            return false;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(current, EnumSet.noneOf(BookingStatus.class)).contains(target);
    }

    public void validateTransition(BookingStatus current, BookingStatus target) {
        if (!canTransition(current, target)) {
            throw new ConflictException("INVALID_BOOKING_TRANSITION",
                    "Cannot transition booking from " + current + " to " + target);
        }
    }
}
