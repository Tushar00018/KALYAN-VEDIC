package com.service.serviceMgmt.producers;

import com.service.serviceMgmt.model.ServiceDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ServiceProducer {

    private final KafkaTemplate<String, ServiceDocument> kafkaTemplate;
    public static final String SERVICE_TOPIC = "SERVICE-TOPIC";

    public void publishServiceDocumentEvent(ServiceDocument serviceDocument) {
        log.info("Publishing Serving document : {}", serviceDocument);
        kafkaTemplate.send(SERVICE_TOPIC, serviceDocument);
    }
}
