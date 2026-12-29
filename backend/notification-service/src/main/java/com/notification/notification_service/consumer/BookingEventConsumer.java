package com.notification.notification_service.consumer;

import com.common.common_module.events.BookingEvent;
import com.common.common_module.utility.Constants;
import com.common.common_module.utility.TracingSupport;
import com.notification.notification_service.service.NotificationService;
import io.micrometer.tracing.Tracer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingEventConsumer {

    private final NotificationService notificationService;
    private final ObjectProvider<Tracer> tracerProvider;

    @KafkaListener(
            topics = Constants.BOOKING_EVENTS_TOPIC,
            groupId = "notification-group"
    )
    public void onBookingEvent(ConsumerRecord<String, BookingEvent> record, Acknowledgment ack) {
        Tracer tracer = tracerProvider.getIfAvailable();
        BookingEvent event = record.value();
        if (event != null) {
            TracingSupport.tagCurrentSpan(tracer, "booking.id", event.getBookingId());
            TracingSupport.tagCurrentSpan(tracer, "event.id", event.getEventId());
            if (event.getEventType() != null) {
                TracingSupport.tagCurrentSpan(tracer, "event.type", event.getEventType().name());
            }
            TracingSupport.tagCurrentSpan(tracer, "user.id", event.getUserId());
        }
        try {
            notificationService.processBookingEvent(event);
            ack.acknowledge();
        } catch (Exception ex) {
            TracingSupport.recordError(tracer, ex);
            log.error("Failed processing BookingEvent topic={}, partition={}, offset={}",
                    record.topic(), record.partition(), record.offset(), ex);
            throw ex;
        }
    }
}
