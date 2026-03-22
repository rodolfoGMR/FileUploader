package com.filesender.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

/**
 * Kafka configuration.
 *
 * <p>Creates topic beans and the KafkaTemplate used by KafkaProducerUtil.</p>
 */
@Configuration
public class KafkaConfig {

    @Value("${kafka.topics.file-uploaded}")
    private String fileUploadedTopic;

    /**
     * Creates the KafkaTemplate bean. Spring auto-configures the ProducerFactory
     * based on application.yml properties.
     */
    @Bean
    public KafkaTemplate<String, String> kafkaTemplate(ProducerFactory<String, String> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }

    /**
     * Auto-creates the file-uploaded topic in Redpanda if it does not exist.
     * Partitions: 3, Replicas: 1 (suitable for a single-broker dev setup).
     */
    @Bean
    public NewTopic fileUploadedTopic() {
        return TopicBuilder.name(fileUploadedTopic)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
