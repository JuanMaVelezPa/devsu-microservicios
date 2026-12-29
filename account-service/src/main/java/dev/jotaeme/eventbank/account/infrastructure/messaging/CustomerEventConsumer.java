package dev.jotaeme.eventbank.account.infrastructure.messaging;

import dev.jotaeme.eventbank.account.api.context.CorrelationContext;
import dev.jotaeme.eventbank.account.api.filter.CorrelationIdFilter;
import dev.jotaeme.eventbank.account.application.CustomerReferenceSyncService;
import dev.jotaeme.eventbank.account.application.event.InvalidCustomerEventException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
public class CustomerEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(CustomerEventConsumer.class);
    private static final String HEADER_EVENT_ID = "eventId";
    private static final String HEADER_EVENT_TYPE = "eventType";
    private static final String HEADER_CORRELATION_ID = "correlationId";

    private final CustomerReferenceSyncService syncService;

    public CustomerEventConsumer(CustomerReferenceSyncService syncService) {
        this.syncService = syncService;
    }

    @KafkaListener(topics = "${eventbank.kafka.topic-customer-events}")
    public void onCustomerEvent(ConsumerRecord<String, String> record) {
        UUID eventId = parseUuidHeader(record, HEADER_EVENT_ID);
        String eventType = readHeader(record, HEADER_EVENT_TYPE);
        String correlationId = readHeader(record, HEADER_CORRELATION_ID);

        if (eventId == null || eventType == null || eventType.isBlank()) {
            throw new InvalidCustomerEventException("Missing required Kafka headers: eventId, eventType");
        }

        try {
            applyCorrelationContext(correlationId);
            log.debug("Kafka event received: type={} eventId={}", eventType, eventId);
            syncService.processEvent(eventId, eventType, record.value());
        } finally {
            MDC.clear();
            CorrelationContext.clear();
        }
    }

    private void applyCorrelationContext(String correlationId) {
        if (correlationId != null && !correlationId.isBlank()) {
            MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
            CorrelationContext.set(correlationId);
        }
    }

    private UUID parseUuidHeader(ConsumerRecord<String, String> record, String headerName) {
        String value = readHeader(record, headerName);
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new InvalidCustomerEventException("Header " + headerName + " is not a UUID", ex);
        }
    }

    private String readHeader(ConsumerRecord<String, String> record, String headerName) {
        var header = record.headers().lastHeader(headerName);
        if (header == null) {
            return null;
        }
        return new String(header.value(), StandardCharsets.UTF_8);
    }
}
