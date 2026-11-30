package com.service.serviceMgmt;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Smoke test: Spring context loads cleanly with Elasticsearch disabled,
 * Kafka mocked out, and an in-memory MongoDB URI.
 *
 * <p>elastic.enabled=false (set in test/resources/application.yml) ensures no
 * ElasticsearchClient bean is created and ES repositories are skipped entirely,
 * so this test passes even when the Elastic Cloud subscription has lapsed.
 */
@SpringBootTest(properties = {
        "spring.cloud.bootstrap.enabled=false",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.data.mongodb.uri=mongodb://localhost:27017/kalyan_vedic_test",
        "spring.kafka.listener.auto-startup=false",
        "spring.kafka.admin.auto-create=false",
        "elastic.enabled=false",
        "spring.data.elasticsearch.repositories.enabled=false"
})
class ServicemanagementApplicationTests {

    @MockitoBean
    private KafkaAdmin kafkaAdmin;

    @Test
    void contextLoads() {
    }
}
