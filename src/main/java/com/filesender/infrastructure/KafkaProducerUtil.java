package com.filesender.infrastructure;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Utility class for producing messages to Kafka (Redpanda-compatible).
 *
 * <p>Wraps KafkaTemplate to provide a simpler API and centralised logging.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaProducerUtil {

    private final KafkaTemplate<String, String> kafkaTemplate;

    /**
     * Sends a plain String message to the given Kafka topic.
     *
     * @param topic   the topic name
     * @param payload the message payload (typically JSON)
     */
    public void sendMessage(String topic, String payload) {
        log.info("Publishing message to topic [{}] | payload: {}", topic, payload);

        CompletableFuture<SendResult<String, String>> future =
                kafkaTemplate.send(topic, payload);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish message to topic [{}]: {}", topic, ex.getMessage(), ex);
            } else {
                log.info("Message delivered to topic [{}] | partition={} | offset={}",
                        topic,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }

    /**
     * Sends a keyed message to the given Kafka topic.
     *
     * @param topic   the topic name
     * @param key     the message key (for partition routing)
     * @param payload the message payload
     */
    public void sendMessage(String topic, String key, String payload) {
        log.info("Publishing keyed message to topic [{}] | key={} | payload: {}", topic, key, payload);

        CompletableFuture<SendResult<String, String>> future =
                kafkaTemplate.send(topic, key, payload);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish keyed message to topic [{}]: {}", topic, ex.getMessage(), ex);
            } else {
                log.info("Keyed message delivered to topic [{}] | key={} | partition={} | offset={}",
                        topic, key,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
