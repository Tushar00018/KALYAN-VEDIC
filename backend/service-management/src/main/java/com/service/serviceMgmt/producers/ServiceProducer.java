package com.service.serviceMgmt.producers;

import com.service.serviceMgmt.kafkaTopicConfig.KafkaTopicConfig;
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

    public void publishServiceDocumentEvent(ServiceDocument serviceDocument) {
        log.info("Publishing Serving document : {}", serviceDocument);
        kafkaTemplate.send(KafkaTopicConfig.SERVICE_TOPIC, serviceDocument.getId() ,serviceDocument);
    }
}
