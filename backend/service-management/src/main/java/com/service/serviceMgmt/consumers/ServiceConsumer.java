package com.service.serviceMgmt.consumers;

import com.service.serviceMgmt.indices.ServiceIndex;
import com.service.serviceMgmt.kafkaTopicConfig.KafkaTopicConfig;
import com.service.serviceMgmt.mappers.ServiceMapper;
import com.service.serviceMgmt.model.ServiceDocument;
import com.service.serviceMgmt.model.ServiceResource;
import com.service.serviceMgmt.producers.ServiceProducer;
import com.service.serviceMgmt.repository.ResourceRepo;
import com.service.serviceMgmt.repository.ServiceElasticRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ServiceConsumer {

    private static final String GROUP_ID = "consumer-group";

    private final ResourceRepo resourceRepo;
    private final ServiceElasticRepo serviceElasticRepo;

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 2000),
            concurrency = "1",
            dltTopicSuffix = "-DLT",
            exclude = { IllegalStateException.class }
    )
    @KafkaListener(
            topics = KafkaTopicConfig.SERVICE_TOPIC,
            groupId = GROUP_ID,
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeServiceDocumentEvent(
            ConsumerRecord<String, ServiceDocument> record,
            Acknowledgment ack
    ) {
        ServiceDocument serviceDocument = record.value();

        try {
            String resourceId = extractResourceId(serviceDocument);
            Optional<ServiceResource> resourceOpt = resourceRepo.findById(resourceId);

            if (resourceOpt.isEmpty()) {
                log.warn(
                        "Skipping message: resource not found [resourceId={}, topic={}, partition={}, offset={}]",
                        resourceId, record.topic(), record.partition(), record.offset()
                );

                ack.acknowledge();
                return;
            }

            serviceDocument.setResource(resourceOpt.get());
            ServiceIndex serviceIndex = ServiceMapper.toServiceDocToIndex(serviceDocument);
            serviceElasticRepo.save(serviceIndex);

            log.info(
                    "Indexed service successfully [serviceId={}, partition={}, offset={}]",
                    serviceIndex.getId(), record.partition(), record.offset()
            );
            ack.acknowledge();
        } catch (IllegalStateException e) {
            log.error("Non-retractable, non-DLT error. Skipping message: {}", e.getMessage());
            ack.acknowledge();

        } catch (Exception e) {
            log.error(
                    "Transient failure processing message [topic={}, partition={}, offset={}]",
                    record.topic(),
                    record.partition(),
                    record.offset(),
                    e
            );
            throw e;
        }
    }

    @KafkaListener(
            topics = KafkaTopicConfig.SERVICE_TOPIC + "-DLT",
            groupId = GROUP_ID
    )
    public void consumeDLTofServiceDocumentEvent(
            ServiceDocument serviceDocument,
            @Header(KafkaHeaders.DLT_EXCEPTION_MESSAGE) String exception,
            @Header(KafkaHeaders.ORIGINAL_TOPIC) String topicName,
            @Header(KafkaHeaders.ORIGINAL_PARTITION) String partition,
            @Header(KafkaHeaders.ORIGINAL_OFFSET) String offset
    ) {
        log.warn("SERVICE-TOPIC-DLT topic received message: Payload: {}, Error message: {}, Topic name: {}, Partition: {}, Offset: {}",
                serviceDocument, exception, topicName, partition, offset);
    }

    private String extractResourceId(ServiceDocument serviceDocument) {
        if (serviceDocument == null ||
                serviceDocument.getResource() == null ||
                serviceDocument.getResource().getId() == null) {
            log.error("Invalid ServiceDocument: missing resource ID");
            throw new IllegalStateException("Invalid ServiceDocument: missing resource ID");
        }
        return serviceDocument.getResource().getId();
    }
}
