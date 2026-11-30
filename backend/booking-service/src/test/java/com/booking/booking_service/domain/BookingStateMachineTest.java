package com.booking.booking_service.domain;

import com.booking.booking_service.enums.BookingStatus;
import com.common.common_module.exception.ConflictException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BookingStateMachineTest {

    private final BookingStateMachine stateMachine = new BookingStateMachine();

    @Test
    void shouldAllowValidLifecycleTransitions() {
        assertTrue(stateMachine.canTransition(BookingStatus.PENDING_PAYMENT, BookingStatus.CONFIRMED));
        assertTrue(stateMachine.canTransition(BookingStatus.PENDING_PAYMENT, BookingStatus.PAYMENT_FAILED));
        assertTrue(stateMachine.canTransition(BookingStatus.PAYMENT_FAILED, BookingStatus.CONFIRMED));
        assertTrue(stateMachine.canTransition(BookingStatus.CONFIRMED, BookingStatus.CANCELLED));
        assertTrue(stateMachine.canTransition(BookingStatus.CANCELLED, BookingStatus.REFUNDED));
    }

    @Test
    void shouldRejectInvalidTransitions() {
        assertThrows(ConflictException.class,
                () -> stateMachine.validateTransition(BookingStatus.EXPIRED, BookingStatus.CONFIRMED));
        assertThrows(ConflictException.class,
                () -> stateMachine.validateTransition(BookingStatus.REFUNDED, BookingStatus.CANCELLED));
        assertThrows(ConflictException.class,
                () -> stateMachine.validateTransition(BookingStatus.PENDING_PAYMENT, BookingStatus.REFUNDED));
    }
}
