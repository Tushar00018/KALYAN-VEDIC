package com.service.serviceMgmt.kafkaTopicConfig;

import lombok.Data;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import java.util.List;

@Configuration
public class KafkaTopicConfig {

    @Data
    public static class TopicConfig {
        final int replicas;
        final int partitions;
        final String topicName;

        TopicConfig(int partitions, int replicas, String topicName) {
            this.replicas = replicas;
            this.partitions = partitions;
            this.topicName = topicName;
        }
    }

    public static final String ORDER_TOPIC = "order-topic";
    public static final String SERVICE_TOPIC = "service-topic";
    public static final String PAYMENT_TOPIC = "payment-topic";

    public static final List<TopicConfig> TOPIC_CONFIGS  = List.of(
            new TopicConfig(6, 1, ORDER_TOPIC),
            new TopicConfig(4, 1, SERVICE_TOPIC),
            new TopicConfig(3, 1, PAYMENT_TOPIC));

    @Bean
    public List<NewTopic> topics() {
        return TOPIC_CONFIGS .stream()
                .map(topicConfig ->
                        TopicBuilder.name(topicConfig.getTopicName())
                        .replicas(topicConfig.getReplicas())
                        .partitions(topicConfig.getPartitions())
                        .build())
                .toList();
    }
}
