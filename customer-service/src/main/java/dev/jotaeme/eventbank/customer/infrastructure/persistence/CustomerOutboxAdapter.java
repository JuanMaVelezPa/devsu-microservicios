package dev.jotaeme.eventbank.customer.infrastructure.persistence;

import dev.jotaeme.eventbank.customer.api.context.CorrelationContext;
import dev.jotaeme.eventbank.customer.application.event.CustomerEventType;
import dev.jotaeme.eventbank.customer.application.port.CustomerOutboxPort;
import dev.jotaeme.eventbank.customer.domain.model.Customer;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Repository
public class CustomerOutboxAdapter implements CustomerOutboxPort {

    private final OutboxEventJpaRepository outboxRepository;

    public CustomerOutboxAdapter(OutboxEventJpaRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Override
    public void enqueueCreated(Customer customer) {
        saveEvent(CustomerEventType.CREATED, customer.getId(), customerPayload(customer));
    }

    @Override
    public void enqueueUpdated(Customer customer) {
        saveEvent(CustomerEventType.UPDATED, customer.getId(), customerPayload(customer));
    }

    @Override
    public void enqueueDeleted(Long customerId) {
        saveEvent(CustomerEventType.DELETED, customerId, Map.of("id", customerId));
    }

    private Map<String, Object> customerPayload(Customer customer) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", customer.getId());
        payload.put("name", customer.getName());
        payload.put("identification", customer.getIdentification());
        payload.put("active", customer.isActive());
        return payload;
    }

    private void saveEvent(String eventType, Long aggregateId, Map<String, Object> payload) {
        OutboxEvent event = new OutboxEvent();
        event.setId(UUID.randomUUID());
        event.setAggregateType(CustomerEventType.AGGREGATE_TYPE);
        event.setAggregateId(aggregateId);
        event.setEventType(eventType);
        event.setPayload(payload);
        event.setCorrelationId(parseCorrelationId(CorrelationContext.get()));
        outboxRepository.save(event);
    }

    private UUID parseCorrelationId(String correlationId) {
        if (correlationId == null || correlationId.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(correlationId);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
