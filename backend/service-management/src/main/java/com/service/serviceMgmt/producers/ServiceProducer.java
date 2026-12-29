package com.service.serviceMgmt.producers;

import com.common.common_module.utility.TracingSupport;
import com.service.serviceMgmt.kafkaTopicConfig.KafkaTopicConfig;
import com.service.serviceMgmt.model.ServiceDocument;
import io.micrometer.tracing.Tracer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ServiceProducer {

    private final KafkaTemplate<String, ServiceDocument> kafkaTemplate;
    private final ObjectProvider<Tracer> tracerProvider;

    public void publishServiceDocumentEvent(ServiceDocument serviceDocument) {
        Tracer tracer = tracerProvider.getIfAvailable();
        TracingSupport.tagCurrentSpan(tracer, "service.id", serviceDocument.getId());
        log.info("Publishing Serving document : {}", serviceDocument);
        kafkaTemplate.send(KafkaTopicConfig.SERVICE_TOPIC, serviceDocument.getId(), serviceDocument);
    }
}
