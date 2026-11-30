package com.notification.notification_service.consumer;

import com.common.common_module.events.BookingEvent;
import com.common.common_module.utility.Constants;
import com.notification.notification_service.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingEventConsumer {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = Constants.BOOKING_EVENTS_TOPIC,
            groupId = "notification-group"
    )
    public void onBookingEvent(ConsumerRecord<String, BookingEvent> record, Acknowledgment ack) {
        try {
            notificationService.processBookingEvent(record.value());
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("Failed processing BookingEvent topic={}, partition={}, offset={}",
                    record.topic(), record.partition(), record.offset(), ex);
            throw ex;
        }
    }
}
