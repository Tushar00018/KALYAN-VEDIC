package com.booking.booking_service.service;

import com.booking.booking_service.dto.CancelBookingRequest;
import com.booking.booking_service.dto.CreateBookingRequest;
import com.booking.booking_service.dto.VerifyPaymentRequest;
import com.booking.booking_service.enums.BookingStatus;
import com.booking.booking_service.enums.EventType;
import com.booking.booking_service.enums.PaymentStatus;
import com.booking.booking_service.repository.OutboxEventRepository;
import com.common.common_module.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.cloud.bootstrap.enabled=false",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
class BookingConcurrencyAndIdempotencyIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @MockitoBean
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void concurrentOverlappingBookingsShouldAllowOnlyOneWinner() throws Exception {
        String hallId = "hall-concurrent-" + UUID.randomUUID();
        LocalDate eventDate = LocalDate.now().plusDays(14);
        int threads = 6;

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                // Overlapping windows: 10:00-14:00 and 12:00-16:00
                LocalTime slotStart = (idx % 2 == 0) ? LocalTime.of(10, 0) : LocalTime.of(12, 0);
                LocalTime slotEnd = (idx % 2 == 0) ? LocalTime.of(14, 0) : LocalTime.of(16, 0);

                CreateBookingRequest req = buildRequest(hallId, eventDate, slotStart, slotEnd);
                try {
                    bookingService.createBooking(
                            req,
                            "idem-concurrent-" + idx + "-" + UUID.randomUUID(),
                            "user-" + idx,
                            "user" + idx + "@example.com",
                            "Guest " + idx
                    );
                    successes.incrementAndGet();
                } catch (ConflictException ex) {
                    conflicts.incrementAndGet();
                }
                return null;
            }));
        }

        ready.await(5, TimeUnit.SECONDS);
        start.countDown();
        for (Future<?> f : futures) {
            f.get(15, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertEquals(1, successes.get(), "Exactly one overlapping booking must succeed");
        assertEquals(threads - 1, conflicts.get(), "All other overlapping requests must fail with ConflictException");
    }

    @Test
    void idempotentReplayShouldReturnSameBookingAndOrder() {
        String hallId = "hall-idem-" + UUID.randomUUID();
        LocalDate eventDate = LocalDate.now().plusDays(20);
        String idempotencyKey = "idem-replay-" + UUID.randomUUID();

        var req = buildRequest(hallId, eventDate, LocalTime.of(9, 0), LocalTime.of(12, 0));
        var first = bookingService.createBooking(req, idempotencyKey, "u-1", "u1@example.com", "Aarav");
        var second = bookingService.createBooking(req, idempotencyKey, "u-1", "u1@example.com", "Aarav");

        assertEquals(first.getId(), second.getId());
        assertEquals(first.getBookingReference(), second.getBookingReference());
        assertEquals(first.getPayment().getGatewayOrderId(), second.getPayment().getGatewayOrderId());
    }

    @Test
    void fullPaymentFailureRetryConfirmationAndRefundLifecycle() {
        String hallId = "hall-lifecycle-" + UUID.randomUUID();
        LocalDate eventDate = LocalDate.now().plusDays(10); // >= 72h -> 100% refund on cancel

        var req = buildRequest(hallId, eventDate, LocalTime.of(16, 0), LocalTime.of(20, 0));
        var created = bookingService.createBooking(
                req, "idem-life-" + UUID.randomUUID(), "u-life", "life@example.com", "Kavya");
        assertEquals(BookingStatus.PENDING_PAYMENT, created.getStatus());

        // 1. Simulated payment failure
        var failed = bookingService.verifyAndConfirmPayment(
                VerifyPaymentRequest.builder()
                        .bookingId(created.getId())
                        .gatewayOrderId(created.getPayment().getGatewayOrderId())
                        .gatewayPaymentId("pay_fail_1")
                        .gatewaySignature("SANDBOX_FAIL")
                        .simulateFailure(true)
                        .failureReason("Insufficient funds")
                        .build(),
                "u-life"
        );
        assertEquals(BookingStatus.PAYMENT_FAILED, failed.getStatus());
        assertEquals(PaymentStatus.FAILED, failed.getPayment().getStatus());

        // 2. Retry order & verify success
        var retried = bookingService.retryPaymentOrder(created.getId(), "u-life", "retry-" + UUID.randomUUID());
        assertEquals(BookingStatus.PENDING_PAYMENT, retried.getStatus());

        var confirmed = bookingService.verifyAndConfirmPayment(
                VerifyPaymentRequest.builder()
                        .bookingId(created.getId())
                        .gatewayOrderId(retried.getPayment().getGatewayOrderId())
                        .gatewayPaymentId("pay_ok_1")
                        .gatewaySignature("SANDBOX_VERIFIED")
                        .build(),
                "u-life"
        );
        assertEquals(BookingStatus.CONFIRMED, confirmed.getStatus());
        assertEquals(PaymentStatus.CAPTURED, confirmed.getPayment().getStatus());

        // Idempotent duplicate confirmation should stay CONFIRMED without errors
        var duplicateConfirm = bookingService.verifyAndConfirmPayment(
                VerifyPaymentRequest.builder()
                        .bookingId(created.getId())
                        .gatewayOrderId(retried.getPayment().getGatewayOrderId())
                        .gatewayPaymentId("pay_ok_1")
                        .gatewaySignature("SANDBOX_VERIFIED")
                        .build(),
                "u-life"
        );
        assertEquals(BookingStatus.CONFIRMED, duplicateConfirm.getStatus());

        // Slot should currently be unavailable
        var availWhileBooked = bookingService.getAvailability(hallId, eventDate, LocalTime.of(17, 0), LocalTime.of(19, 0));
        assertFalse(availWhileBooked.isAvailable());

        // 3. Cancel & verify 100% refund + slot released
        var cancelled = bookingService.cancelBooking(created.getId(), "u-life", "USER", new CancelBookingRequest("Event rescheduled"));
        assertEquals(BookingStatus.REFUNDED, cancelled.getStatus());
        assertFalse(cancelled.getRefunds().isEmpty());
        assertEquals(0, created.getTotalAmount().compareTo(cancelled.getRefunds().get(0).getAmount()));

        var availAfterCancel = bookingService.getAvailability(hallId, eventDate, LocalTime.of(17, 0), LocalTime.of(19, 0));
        assertTrue(availAfterCancel.isAvailable());
        assertFalse(outboxEventRepository.findAll().isEmpty());
    }

    private CreateBookingRequest buildRequest(String hallId, LocalDate date, LocalTime start, LocalTime end) {
        return CreateBookingRequest.builder()
                .hallId(hallId)
                .hallName("Kalyan Vedic Royal Hall")
                .hallAddress("Jayanagar, Bengaluru")
                .hallHourlyRate(new BigDecimal("5000.00"))
                .eventType(EventType.ENGAGEMENT)
                .eventDate(date)
                .startTime(start)
                .endTime(end)
                .guestCount(250)
                .contactName("Aarav Sharma")
                .contactPhone("9876543210")
                .contactEmail("aarav@example.com")
                .addons(List.of(CreateBookingRequest.AddonRequest.builder()
                        .serviceId("svc-catering-1")
                        .serviceName("Sattvic Feast")
                        .serviceType("CATERING")
                        .quantity(1)
                        .unitPrice(new BigDecimal("15000.00"))
                        .build()))
                .build();
    }
}
