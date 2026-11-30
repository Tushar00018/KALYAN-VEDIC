package com.booking.booking_service.service;

import com.booking.booking_service.enums.OutboxStatus;
import com.booking.booking_service.model.OutboxEvent;
import com.booking.booking_service.repository.OutboxEventRepository;
import com.common.common_module.events.BookingEvent;
import com.common.common_module.utility.Constants;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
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

        for (OutboxEvent outbox : pending) {
            try {
                BookingEvent event = objectMapper.readValue(outbox.getPayload(), BookingEvent.class);
                kafkaTemplate.send(Constants.BOOKING_EVENTS_TOPIC, outbox.getAggregateId(), event)
                        .get(3, TimeUnit.SECONDS);
                outbox.setStatus(OutboxStatus.PUBLISHED);
                outbox.setPublishedAt(Instant.now());
            } catch (Exception ex) {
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
            }
            outboxEventRepository.save(outbox);
        }
    }
}
