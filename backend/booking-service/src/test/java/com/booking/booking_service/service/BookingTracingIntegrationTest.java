package com.booking.booking_service.service;

import com.booking.booking_service.dto.CreateBookingRequest;
import com.booking.booking_service.enums.EventType;
import com.booking.booking_service.enums.OutboxStatus;
import com.booking.booking_service.model.OutboxEvent;
import com.booking.booking_service.repository.OutboxEventRepository;
import com.common.common_module.utility.Constants;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.cloud.bootstrap.enabled=false",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
class BookingTracingIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingSchedulers bookingSchedulers;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private Tracer tracer;

    @MockitoBean
    private KafkaTemplate<String, Object> kafkaTemplate;

    @AfterEach
    void cleanupMdc() {
        MDC.clear();
    }

    @Test
    void shouldCaptureTraceParentInOutboxAndPropagateWhenPublishing() {
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        String correlationId = "corr-" + UUID.randomUUID();
        MDC.put(Constants.MDC_CORRELATION_ID, correlationId);

        Span rootSpan = tracer.nextSpan().name("test.booking.create").start();
        String expectedTraceId = rootSpan.context().traceId();

        String bookingId;
        try (Tracer.SpanInScope scope = tracer.withSpan(rootSpan)) {
            CreateBookingRequest req = CreateBookingRequest.builder()
                    .hallId("hall-trace-" + UUID.randomUUID())
                    .hallName("Vedic Tracing Pavilion")
                    .eventType(EventType.WEDDING)
                    .eventDate(LocalDate.now().plusDays(20))
                    .startTime(LocalTime.of(10, 0))
                    .endTime(LocalTime.of(13, 0))
                    .guestCount(150)
                    .hallHourlyRate(BigDecimal.valueOf(5000))
                    .contactName("Ananya")
                    .contactPhone("9988776655")
                    .contactEmail("ananya@example.com")
                    .build();

            bookingId = bookingService.createBooking(
                    req,
                    "idem-" + UUID.randomUUID(),
                    "user-trace-1",
                    "ananya@example.com",
                    "Ananya"
            ).getId();
        } finally {
            rootSpan.end();
        }

        List<OutboxEvent> pending = outboxEventRepository.findAll().stream()
                .filter(e -> bookingId.equals(e.getAggregateId()))
                .toList();

        assertEquals(1, pending.size());
        OutboxEvent outbox = pending.get(0);
        assertEquals(correlationId, outbox.getCorrelationId());
        assertNotNull(outbox.getTraceParent());
        assertTrue(outbox.getTraceParent().startsWith("00-" + expectedTraceId + "-"));

        // Clear MDC before scheduler runs to simulate async background thread
        MDC.clear();
        bookingSchedulers.publishOutboxEvents();

        OutboxEvent published = outboxEventRepository.findById(outbox.getId()).orElseThrow();
        assertEquals(OutboxStatus.PUBLISHED, published.getStatus());
    }
}
