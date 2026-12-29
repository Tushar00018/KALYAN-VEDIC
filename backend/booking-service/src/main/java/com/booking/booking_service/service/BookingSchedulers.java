package com.booking.booking_service.service;

import com.booking.booking_service.enums.OutboxStatus;
import com.booking.booking_service.model.OutboxEvent;
import com.booking.booking_service.repository.OutboxEventRepository;
import com.common.common_module.events.BookingEvent;
import com.common.common_module.utility.Constants;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingSchedulers {

    private static final int MAX_OUTBOX_RETRIES = 5;

    private final BookingService bookingService;
    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<Tracer> tracerProvider;
    private final ObjectProvider<Propagator> propagatorProvider;

    @Scheduled(fixedDelayString = "${app.booking.expiration-check-ms:60000}")
    public void expireStaleBookingHolds() {
        try {
            int expiredCount = bookingService.expireStaleHolds();
            if (expiredCount > 0) {
                log.info("Expired {} stale booking holds and released their slots", expiredCount);
            }
        } catch (Exception ex) {
            log.error("Failed while expiring stale booking holds: {}", ex.getMessage());
        }
    }

    @Scheduled(fixedDelayString = "${app.booking.outbox-poll-ms:5000}")
    @Transactional
    public void publishOutboxEvents() {
        List<OutboxEvent> pending = outboxEventRepository.findByStatusOrderByCreatedAtAsc(
                OutboxStatus.PENDING, PageRequest.of(0, 25));

        Tracer tracer = tracerProvider.getIfAvailable();
        Propagator propagator = propagatorProvider.getIfAvailable();

        for (OutboxEvent outbox : pending) {
            String previousCorrelationId = MDC.get(Constants.MDC_CORRELATION_ID);
            if (outbox.getCorrelationId() != null && !outbox.getCorrelationId().isBlank()) {
                MDC.put(Constants.MDC_CORRELATION_ID, outbox.getCorrelationId());
            }
            Span outboxSpan = startOutboxSpan(tracer, propagator, outbox);
            try (Tracer.SpanInScope ignored = (tracer != null && outboxSpan != null)
                    ? tracer.withSpan(outboxSpan)
                    : null) {
                BookingEvent event = objectMapper.readValue(outbox.getPayload(), BookingEvent.class);
                kafkaTemplate.send(Constants.BOOKING_EVENTS_TOPIC, outbox.getAggregateId(), event)
                        .get(3, TimeUnit.SECONDS);
                outbox.setStatus(OutboxStatus.PUBLISHED);
                outbox.setPublishedAt(Instant.now());
            } catch (Exception ex) {
                if (outboxSpan != null) {
                    outboxSpan.error(ex);
                }
                int attempts = outbox.getRetryCount() + 1;
                outbox.setRetryCount(attempts);
                if (attempts >= MAX_OUTBOX_RETRIES) {
                    outbox.setStatus(OutboxStatus.FAILED);
                    log.error("Outbox event {} permanently failed after {} attempts: {}",
                            outbox.getId(), attempts, ex.getMessage());
                } else {
                    log.warn("Outbox event {} publish attempt {}/{} failed: {}",
                            outbox.getId(), attempts, MAX_OUTBOX_RETRIES, ex.getMessage());
                }
            } finally {
                if (outboxSpan != null) {
                    outboxSpan.end();
                }
                if (previousCorrelationId != null) {
                    MDC.put(Constants.MDC_CORRELATION_ID, previousCorrelationId);
                } else {
                    MDC.remove(Constants.MDC_CORRELATION_ID);
                }
            }
            outboxEventRepository.save(outbox);
        }
    }

    private Span startOutboxSpan(Tracer tracer, Propagator propagator, OutboxEvent outbox) {
        if (tracer == null) {
            return null;
        }
        Span.Builder builder;
        if (propagator != null && outbox.getTraceParent() != null && !outbox.getTraceParent().isBlank()) {
            Map<String, String> carrier = Map.of(Constants.HEADER_TRACEPARENT, outbox.getTraceParent());
            builder = propagator.extract(carrier, Map::get);
        } else {
            builder = tracer.spanBuilder();
        }
        builder.name("outbox.publish")
                .kind(Span.Kind.PRODUCER)
                .tag("outbox.event.id", outbox.getId())
                .tag("booking.id", outbox.getAggregateId())
                .tag("event.type", outbox.getEventType())
                .tag("messaging.destination.name", Constants.BOOKING_EVENTS_TOPIC);
        if (outbox.getCorrelationId() != null && !outbox.getCorrelationId().isBlank()) {
            builder.tag("correlation.id", outbox.getCorrelationId());
        }
        return builder.start();
    }
}
