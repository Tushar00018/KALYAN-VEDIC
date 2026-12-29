package com.booking.booking_service.service;

import com.booking.booking_service.domain.BookingPricingCalculator;
import com.booking.booking_service.domain.BookingStateMachine;
import com.booking.booking_service.dto.*;
import com.booking.booking_service.enums.*;
import com.booking.booking_service.model.*;
import com.booking.booking_service.payment.PaymentGatewayRouter;
import com.booking.booking_service.payment.PaymentGatewayStrategy;
import com.booking.booking_service.repository.*;
import com.common.common_module.events.BookingEvent;
import com.common.common_module.events.BookingEventType;
import com.common.common_module.exception.BusinessException;
import com.common.common_module.exception.ConflictException;
import com.common.common_module.exception.ForbiddenException;
import com.common.common_module.exception.ResourceNotFoundException;
import com.common.common_module.response.PagedResponse;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.TracingSupport;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final BookingSlotRepository slotRepository;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final HallScheduleLockService lockService;
    private final BookingStateMachine stateMachine;
    private final BookingPricingCalculator pricingCalculator;
    private final PaymentGatewayRouter gatewayRouter;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<Tracer> tracerProvider;
    private final ObjectProvider<Propagator> propagatorProvider;

    @Value("${app.booking.hold-ttl-minutes:15}")
    private int holdTtlMinutes;

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailability(String hallId, LocalDate date, LocalTime startTime, LocalTime endTime) {
        Instant now = Instant.now();
        List<BookingSlot> activeSlots = slotRepository.findActiveSlotsForHallAndDate(hallId, date, now);

        List<AvailabilityResponse.TimeWindow> windows = activeSlots.stream()
                .map(slot -> AvailabilityResponse.TimeWindow.builder()
                        .startTime(slot.getStartTime())
                        .endTime(slot.getEndTime())
                        .status(slot.getStatus().name())
                        .build())
                .toList();

        boolean available = true;
        String message = "Available for selected date";
        if (startTime != null && endTime != null) {
            if (!endTime.isAfter(startTime)) {
                available = false;
                message = "End time must be after start time";
            } else {
                boolean overlaps = activeSlots.stream()
                        .anyMatch(s -> s.getStartTime().isBefore(endTime) && s.getEndTime().isAfter(startTime));
                if (overlaps) {
                    available = false;
                    message = "Requested time slot overlaps with an existing reservation";
                } else {
                    message = "Requested hourly slot is available";
                }
            }
        }

        return AvailabilityResponse.builder()
                .hallId(hallId)
                .eventDate(date)
                .available(available)
                .message(message)
                .bookedWindows(windows)
                .build();
    }

    @Transactional
    public BookingResponse createBooking(
            CreateBookingRequest req,
            String idempotencyKey,
            String userId,
            String userEmail,
            String userName
    ) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BusinessException("IDEMPOTENCY_KEY_REQUIRED", "Idempotency-Key header is required");
        }

        // Idempotent replay check
        Optional<Booking> existingOpt = bookingRepository.findByIdempotencyKey(idempotencyKey);
        if (existingOpt.isPresent()) {
            Booking existing = existingOpt.get();
            if (!existing.getUserId().equals(userId)) {
                throw new ForbiddenException("Idempotency key belongs to another user");
            }
            return toResponse(existing);
        }

        validateTimeWindow(req.getStartTime(), req.getEndTime());

        // Acquire pessimistic lock on (hallId, eventDate) to prevent phantom-read double bookings
        lockService.acquireLock(req.getHallId(), req.getEventDate());

        Instant now = Instant.now();
        List<BookingSlot> overlapping = slotRepository.findOverlappingActiveSlots(
                req.getHallId(), req.getEventDate(), req.getStartTime(), req.getEndTime(), now);
        if (!overlapping.isEmpty()) {
            throw new ConflictException("SLOT_UNAVAILABLE",
                    "This convention hall time slot is already reserved or held by another guest.");
        }

        var breakdown = pricingCalculator.calculate(
                req.getHallHourlyRate(), req.getStartTime(), req.getEndTime(), req.getAddons());

        Instant expiresAt = now.plus(Duration.ofMinutes(Math.max(5, holdTtlMinutes)));
        String reference = generateBookingReference(req.getEventDate());

        Booking booking = Booking.builder()
                .bookingReference(reference)
                .userId(userId)
                .userEmail(userEmail)
                .userName(userName != null && !userName.isBlank() ? userName : req.getContactName())
                .hallId(req.getHallId())
                .hallName(req.getHallName())
                .hallAddress(req.getHallAddress())
                .eventType(req.getEventType())
                .eventDate(req.getEventDate())
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .guestCount(req.getGuestCount())
                .status(BookingStatus.PENDING_PAYMENT)
                .baseHallAmount(breakdown.baseHallAmount())
                .addonsAmount(breakdown.addonsAmount())
                .taxAmount(breakdown.taxAmount())
                .totalAmount(breakdown.totalAmount())
                .currency("INR")
                .idempotencyKey(idempotencyKey)
                .expiresAt(expiresAt)
                .contactName(req.getContactName())
                .contactPhone(req.getContactPhone())
                .contactEmail(req.getContactEmail())
                .notes(req.getNotes())
                .build();

        if (req.getAddons() != null) {
            for (var addon : req.getAddons()) {
                BigDecimal lineTotal = addon.getUnitPrice()
                        .multiply(BigDecimal.valueOf(addon.getQuantity()));
                BookingAddonItem item = BookingAddonItem.builder()
                        .booking(booking)
                        .serviceId(addon.getServiceId())
                        .serviceName(addon.getServiceName())
                        .serviceType(addon.getServiceType())
                        .quantity(addon.getQuantity())
                        .unitPrice(addon.getUnitPrice())
                        .totalPrice(lineTotal)
                        .build();
                booking.getAddons().add(item);
            }
        }

        Booking savedBooking = bookingRepository.save(booking);

        BookingSlot slot = BookingSlot.builder()
                .hallId(req.getHallId())
                .eventDate(req.getEventDate())
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .bookingId(savedBooking.getId())
                .status(SlotStatus.HELD)
                .expiresAt(expiresAt)
                .build();
        slotRepository.save(slot);

        PaymentGatewayStrategy gateway = gatewayRouter.activeGateway();
        PaymentGatewayStrategy.GatewayOrder gatewayOrder = gateway.createOrder(
                savedBooking.getBookingReference(), savedBooking.getTotalAmount(), savedBooking.getCurrency());

        Payment payment = Payment.builder()
                .bookingId(savedBooking.getId())
                .userId(userId)
                .gatewayProvider(gatewayOrder.provider())
                .gatewayOrderId(gatewayOrder.orderId())
                .amount(savedBooking.getTotalAmount())
                .currency(savedBooking.getCurrency())
                .status(PaymentStatus.CREATED)
                .idempotencyKey(idempotencyKey + "::pay-init")
                .build();
        paymentRepository.save(payment);

        tagBookingSpan(savedBooking, gatewayOrder.provider().name());
        writeOutboxEvent(savedBooking, BookingEventType.BOOKING_CREATED, BigDecimal.ZERO, null);

        log.info("Created booking hold bookingId={}, ref={}, hallId={}, date={}, {}-{}",
                savedBooking.getId(), savedBooking.getBookingReference(),
                savedBooking.getHallId(), savedBooking.getEventDate(),
                savedBooking.getStartTime(), savedBooking.getEndTime());

        return BookingResponse.from(savedBooking, payment, gatewayOrder.checkoutKeyId(), List.of());
    }

    @Transactional
    public BookingResponse verifyAndConfirmPayment(VerifyPaymentRequest req, String requesterId) {
        Booking booking = bookingRepository.findById(req.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        if (!booking.getUserId().equals(requesterId)) {
            throw new ForbiddenException("You cannot pay for another user's booking");
        }

        Payment payment = paymentRepository.findByGatewayOrderId(req.getGatewayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("PAYMENT_NOT_FOUND", "Payment order not found"));

        if (!payment.getBookingId().equals(booking.getId())) {
            throw new BusinessException("PAYMENT_MISMATCH", "Payment order does not belong to this booking");
        }

        // Idempotent confirmation check
        if (booking.getStatus() == BookingStatus.CONFIRMED && payment.getStatus() == PaymentStatus.CAPTURED) {
            return toResponse(booking);
        }

        Instant now = Instant.now();
        if (booking.getStatus() == BookingStatus.EXPIRED || booking.getExpiresAt().isBefore(now)) {
            if (booking.getStatus() != BookingStatus.EXPIRED) {
                expireBookingInternal(booking);
            }
            throw new ConflictException("BOOKING_EXPIRED",
                    "Your 15-minute reservation hold has expired. Please re-check availability and book again.");
        }

        PaymentGatewayStrategy gateway = gatewayRouter.forProvider(payment.getGatewayProvider());
        boolean verified = !req.isSimulateFailure()
                && gateway.verifySignature(req.getGatewayOrderId(), req.getGatewayPaymentId(), req.getGatewaySignature());

        if (!verified) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setGatewayPaymentId(req.getGatewayPaymentId());
            payment.setFailureReason(req.getFailureReason() != null && !req.getFailureReason().isBlank()
                    ? req.getFailureReason() : "Payment signature verification failed or declined");
            paymentRepository.save(payment);

            stateMachine.validateTransition(booking.getStatus(), BookingStatus.PAYMENT_FAILED);
            booking.setStatus(BookingStatus.PAYMENT_FAILED);
            bookingRepository.save(booking);

            tagBookingSpan(booking, payment.getGatewayProvider().name());
            writeOutboxEvent(booking, BookingEventType.PAYMENT_FAILED, BigDecimal.ZERO, payment.getFailureReason());
            return toResponse(booking);
        }

        stateMachine.validateTransition(booking.getStatus(), BookingStatus.CONFIRMED);
        payment.setStatus(PaymentStatus.CAPTURED);
        payment.setGatewayPaymentId(req.getGatewayPaymentId());
        payment.setGatewaySignature(req.getGatewaySignature());
        payment.setFailureReason(null);
        paymentRepository.save(payment);

        booking.setStatus(BookingStatus.CONFIRMED);
        Booking confirmed = bookingRepository.save(booking);

        slotRepository.findByBookingId(booking.getId()).ifPresent(slot -> {
            slot.setStatus(SlotStatus.BOOKED);
            slotRepository.save(slot);
        });

        tagBookingSpan(confirmed, payment.getGatewayProvider().name());
        writeOutboxEvent(confirmed, BookingEventType.BOOKING_CONFIRMED, BigDecimal.ZERO, null);
        log.info("Confirmed bookingId={}, ref={}, paymentId={}", confirmed.getId(), confirmed.getBookingReference(), payment.getId());
        return toResponse(confirmed);
    }

    @Transactional
    public BookingResponse retryPaymentOrder(String bookingId, String requesterId, String idempotencyKey) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        if (!booking.getUserId().equals(requesterId)) {
            throw new ForbiddenException("Access denied");
        }
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            return toResponse(booking);
        }
        if (booking.getExpiresAt().isBefore(Instant.now()) || booking.getStatus() == BookingStatus.EXPIRED) {
            throw new ConflictException("BOOKING_EXPIRED", "Reservation hold has expired");
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT && booking.getStatus() != BookingStatus.PAYMENT_FAILED) {
            throw new ConflictException("BOOKING_NOT_PAYABLE", "Booking status does not allow payment retry: " + booking.getStatus());
        }

        String payKey = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? idempotencyKey : bookingId + "::retry::" + Instant.now().toEpochMilli();

        Optional<Payment> existingPayment = paymentRepository.findByIdempotencyKey(payKey);
        if (existingPayment.isPresent()) {
            return toResponse(booking);
        }

        PaymentGatewayStrategy gateway = gatewayRouter.activeGateway();
        var order = gateway.createOrder(booking.getBookingReference(), booking.getTotalAmount(), booking.getCurrency());

        Payment payment = Payment.builder()
                .bookingId(booking.getId())
                .userId(requesterId)
                .gatewayProvider(order.provider())
                .gatewayOrderId(order.orderId())
                .amount(booking.getTotalAmount())
                .currency(booking.getCurrency())
                .status(PaymentStatus.CREATED)
                .idempotencyKey(payKey)
                .build();
        paymentRepository.save(payment);

        if (booking.getStatus() == BookingStatus.PAYMENT_FAILED) {
            stateMachine.validateTransition(booking.getStatus(), BookingStatus.PENDING_PAYMENT);
            booking.setStatus(BookingStatus.PENDING_PAYMENT);
            bookingRepository.save(booking);
        }

        tagBookingSpan(booking, order.provider().name());
        return BookingResponse.from(booking, payment, order.checkoutKeyId(), List.of());
    }

    @Transactional
    public BookingResponse cancelBooking(String bookingId, String requesterId, String role, CancelBookingRequest req) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));

        if (!booking.getUserId().equals(requesterId) && !"ADMIN".equalsIgnoreCase(role)) {
            throw new ForbiddenException("You do not have permission to cancel this booking");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.REFUNDED) {
            return toResponse(booking);
        }

        BookingStatus previousStatus = booking.getStatus();
        stateMachine.validateTransition(previousStatus, BookingStatus.CANCELLED);

        Instant now = Instant.now();
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancellationReason(req.getReason());
        booking.setCancelledAt(now);
        bookingRepository.save(booking);

        slotRepository.findByBookingId(booking.getId()).ifPresent(slot -> {
            slot.setStatus(SlotStatus.RELEASED);
            slotRepository.save(slot);
        });

        BigDecimal refundAmount = BigDecimal.ZERO;
        if (previousStatus == BookingStatus.CONFIRMED) {
            Optional<Payment> capturedPaymentOpt = paymentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId())
                    .stream()
                    .filter(p -> p.getStatus() == PaymentStatus.CAPTURED)
                    .findFirst();

            if (capturedPaymentOpt.isPresent()) {
                Payment capturedPayment = capturedPaymentOpt.get();
                refundAmount = pricingCalculator.calculateRefundAmount(
                        capturedPayment.getAmount(), booking.getEventDate(), booking.getStartTime(), now);

                if (refundAmount.compareTo(BigDecimal.ZERO) > 0) {
                    PaymentGatewayStrategy gateway = gatewayRouter.forProvider(capturedPayment.getGatewayProvider());
                    var gatewayRefund = gateway.refund(capturedPayment.getGatewayPaymentId(), refundAmount, req.getReason());

                    Refund refund = Refund.builder()
                            .bookingId(booking.getId())
                            .paymentId(capturedPayment.getId())
                            .userId(booking.getUserId())
                            .gatewayRefundId(gatewayRefund.refundId())
                            .amount(refundAmount)
                            .reason(req.getReason())
                            .status(gatewayRefund.processed() ? RefundStatus.PROCESSED : RefundStatus.PENDING)
                            .build();
                    refundRepository.save(refund);

                    stateMachine.validateTransition(booking.getStatus(), BookingStatus.REFUNDED);
                    booking.setStatus(BookingStatus.REFUNDED);
                    bookingRepository.save(booking);
                    writeOutboxEvent(booking, BookingEventType.REFUND_PROCESSED, refundAmount, req.getReason());
                }
            }
        }

        tagBookingSpan(booking, null);
        writeOutboxEvent(booking, BookingEventType.BOOKING_CANCELLED, refundAmount, req.getReason());
        log.info("Cancelled bookingId={}, previousStatus={}, refundAmount={}", booking.getId(), previousStatus, refundAmount);
        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(String bookingId, String requesterId, String role) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("BOOKING_NOT_FOUND", "Booking not found"));
        if (!booking.getUserId().equals(requesterId)
                && !"ADMIN".equalsIgnoreCase(role)
                && !"PROVIDER".equalsIgnoreCase(role)) {
            throw new ForbiddenException("Access denied to this booking");
        }
        return toResponse(booking);
    }

    @Transactional(readOnly = true)
    public PagedResponse<BookingResponse> getUserBookings(String userId, BookingStatus status, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        PageRequest pageable = PageRequest.of(safePage, safeSize);
        Page<Booking> bookingPage = status != null
                ? bookingRepository.findByUserIdAndStatusOrderByCreatedAtDesc(userId, status, pageable)
                : bookingRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);

        return toPagedResponse(bookingPage);
    }

    @Transactional(readOnly = true)
    public PagedResponse<BookingResponse> getHallBookings(String hallId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        return toPagedResponse(bookingRepository.findByHallIdOrderByEventDateDescStartTimeAsc(
                hallId, PageRequest.of(safePage, safeSize)));
    }

    @Transactional(readOnly = true)
    public PagedResponse<BookingResponse> getAllBookings(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        return toPagedResponse(bookingRepository.findAll(
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    @Transactional
    public void handleRazorpayWebhook(String payload, String signature) {
        PaymentGatewayStrategy razorpay = gatewayRouter.forProvider(PaymentProvider.RAZORPAY);
        if (!razorpay.verifyWebhookSignature(payload, signature)) {
            PaymentGatewayStrategy sandbox = gatewayRouter.forProvider(PaymentProvider.SANDBOX);
            if (!sandbox.verifyWebhookSignature(payload, signature)) {
                throw new ForbiddenException("Invalid webhook signature");
            }
        }
        try {
            var root = objectMapper.readTree(payload);
            String event = root.path("event").asText();
            if ("payment.captured".equals(event)) {
                var entity = root.path("payload").path("payment").path("entity");
                String orderId = entity.path("order_id").asText();
                String paymentId = entity.path("id").asText();
                paymentRepository.findByGatewayOrderId(orderId).ifPresent(payment -> {
                    if (payment.getStatus() != PaymentStatus.CAPTURED) {
                        payment.setStatus(PaymentStatus.CAPTURED);
                        payment.setGatewayPaymentId(paymentId);
                        paymentRepository.save(payment);
                        bookingRepository.findById(payment.getBookingId()).ifPresent(b -> {
                            if (stateMachine.canTransition(b.getStatus(), BookingStatus.CONFIRMED)) {
                                b.setStatus(BookingStatus.CONFIRMED);
                                bookingRepository.save(b);
                                slotRepository.findByBookingId(b.getId()).ifPresent(slot -> {
                                    slot.setStatus(SlotStatus.BOOKED);
                                    slotRepository.save(slot);
                                });
                                writeOutboxEvent(b, BookingEventType.BOOKING_CONFIRMED, BigDecimal.ZERO, null);
                            }
                        });
                    }
                });
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("INVALID_WEBHOOK_PAYLOAD", "Malformed webhook payload");
        }
    }

    @Transactional
    public int expireStaleHolds() {
        List<Booking> expired = bookingRepository.findExpiredHolds(
                List.of(BookingStatus.PENDING_PAYMENT, BookingStatus.PAYMENT_FAILED), Instant.now());
        for (Booking booking : expired) {
            expireBookingInternal(booking);
        }
        return expired.size();
    }

    private void expireBookingInternal(Booking booking) {
        if (!stateMachine.canTransition(booking.getStatus(), BookingStatus.EXPIRED)) {
            return;
        }
        booking.setStatus(BookingStatus.EXPIRED);
        bookingRepository.save(booking);
        slotRepository.findByBookingId(booking.getId()).ifPresent(slot -> {
            slot.setStatus(SlotStatus.RELEASED);
            slotRepository.save(slot);
        });
        writeOutboxEvent(booking, BookingEventType.BOOKING_EXPIRED, BigDecimal.ZERO, "Payment hold window expired");
    }

    private void writeOutboxEvent(Booking booking, BookingEventType type, BigDecimal refundAmount, String reason) {
        BookingEvent event = BookingEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .eventType(type)
                .bookingId(booking.getId())
                .bookingReference(booking.getBookingReference())
                .userId(booking.getUserId())
                .userEmail(booking.getContactEmail() != null ? booking.getContactEmail() : booking.getUserEmail())
                .userName(booking.getUserName())
                .hallId(booking.getHallId())
                .hallName(booking.getHallName())
                .eventDate(booking.getEventDate())
                .startTime(booking.getStartTime())
                .endTime(booking.getEndTime())
                .totalAmount(booking.getTotalAmount())
                .refundAmount(refundAmount)
                .currency(booking.getCurrency())
                .reason(reason)
                .occurredAt(Instant.now())
                .build();

        String traceParent = TracingSupport.injectTraceParent(
                propagatorProvider.getIfAvailable(), tracerProvider.getIfAvailable());
        String correlationId = MDC.get(Constants.MDC_CORRELATION_ID);

        try {
            String json = objectMapper.writeValueAsString(event);
            OutboxEvent outbox = OutboxEvent.builder()
                    .aggregateType("Booking")
                    .aggregateId(booking.getId())
                    .eventType(type.name())
                    .payload(json)
                    .traceParent(traceParent)
                    .correlationId(correlationId)
                    .status(OutboxStatus.PENDING)
                    .build();
            outboxEventRepository.save(outbox);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize BookingEvent", e);
        }
    }

    private void tagBookingSpan(Booking booking, String paymentProvider) {
        Tracer tracer = tracerProvider.getIfAvailable();
        TracingSupport.tagCurrentSpan(tracer, "booking.id", booking.getId());
        TracingSupport.tagCurrentSpan(tracer, "booking.reference", booking.getBookingReference());
        TracingSupport.tagCurrentSpan(tracer, "hall.id", booking.getHallId());
        TracingSupport.tagCurrentSpan(tracer, "booking.status", booking.getStatus() != null ? booking.getStatus().name() : null);
        if (paymentProvider != null) {
            TracingSupport.tagCurrentSpan(tracer, "payment.provider", paymentProvider);
        }
    }

    private void validateTimeWindow(LocalTime startTime, LocalTime endTime) {
        if (!endTime.isAfter(startTime)) {
            throw new BusinessException("INVALID_TIME_RANGE", "End time must be after start time");
        }
        if (Duration.between(startTime, endTime).toMinutes() < 60) {
            throw new BusinessException("MIN_DURATION_REQUIRED", "Minimum booking duration is 1 hour");
        }
    }

    private String generateBookingReference(LocalDate eventDate) {
        String datePart = eventDate.format(DateTimeFormatter.BASIC_ISO_DATE);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "KV-" + datePart + "-" + suffix;
    }

    private PagedResponse<BookingResponse> toPagedResponse(Page<Booking> bookingPage) {
        List<BookingResponse> content = bookingPage.getContent().stream()
                .map(this::toResponse)
                .toList();
        return PagedResponse.<BookingResponse>builder()
                .content(content)
                .page(bookingPage.getNumber())
                .size(bookingPage.getSize())
                .totalElements(bookingPage.getTotalElements())
                .totalPages(bookingPage.getTotalPages())
                .first(bookingPage.isFirst())
                .last(bookingPage.isLast())
                .build();
    }

    private BookingResponse toResponse(Booking booking) {
        Payment latestPayment = paymentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId())
                .stream().findFirst().orElse(null);
        List<Refund> refunds = refundRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId());
        String keyId = null;
        if (latestPayment != null) {
            keyId = latestPayment.getGatewayProvider() == PaymentProvider.SANDBOX
                    ? "rzp_test_kalyan_sandbox" : null;
        }
        return BookingResponse.from(booking, latestPayment, keyId, refunds);
    }
}
