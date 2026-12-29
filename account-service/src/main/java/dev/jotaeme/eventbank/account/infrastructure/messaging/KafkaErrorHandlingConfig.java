package dev.jotaeme.eventbank.account.infrastructure.messaging;

import dev.jotaeme.eventbank.account.application.event.InvalidCustomerEventException;
import dev.jotaeme.eventbank.account.infrastructure.config.EventBankProperties;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

/**
 * Retries a failed event with exponential backoff, then moves it to the dead-letter topic.
 * Invalid events go there without retries.
 */
@Configuration
public class KafkaErrorHandlingConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorHandlingConfig.class);
    private static final String DEAD_LETTER_SUFFIX = ".dlt";
    private static final int MAX_RETRIES = 3;
    private static final int ANY_PARTITION = -1;

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> kafkaTemplate, EventBankProperties properties) {
        var recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate, (record, ex) -> {
            String deadLetterTopic = record.topic() + DEAD_LETTER_SUFFIX;
            log.error("Moving event to {}: partition={} offset={} key={}",
                    deadLetterTopic, record.partition(), record.offset(), record.key(), ex);
            return new TopicPartition(deadLetterTopic, ANY_PARTITION);
        });

        var backOff = new ExponentialBackOffWithMaxRetries(MAX_RETRIES);
        backOff.setInitialInterval(properties.getKafka().getRetryInitialIntervalMs());
        backOff.setMultiplier(2);

        var errorHandler = new DefaultErrorHandler(recoverer, backOff);
        errorHandler.addNotRetryableExceptions(InvalidCustomerEventException.class);
        return errorHandler;
    }
}
