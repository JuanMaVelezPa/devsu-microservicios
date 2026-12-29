package dev.jotaeme.eventbank.account.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.jotaeme.eventbank.account.application.dto.CustomerDeletedPayload;
import dev.jotaeme.eventbank.account.application.dto.CustomerEventPayload;
import dev.jotaeme.eventbank.account.application.event.CustomerEventType;
import dev.jotaeme.eventbank.account.application.event.InvalidCustomerEventException;
import dev.jotaeme.eventbank.account.application.port.BusinessMetricsPort;
import dev.jotaeme.eventbank.account.application.port.CustomerReferenceRepositoryPort;
import dev.jotaeme.eventbank.account.application.port.ProcessedEventRepositoryPort;
import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class CustomerReferenceSyncService {

    private static final Logger log = LoggerFactory.getLogger(CustomerReferenceSyncService.class);

    private final CustomerReferenceRepositoryPort customerReferenceRepository;
    private final ProcessedEventRepositoryPort processedEventRepository;
    private final ObjectMapper objectMapper;
    private final BusinessMetricsPort businessMetrics;

    public CustomerReferenceSyncService(
            CustomerReferenceRepositoryPort customerReferenceRepository,
            ProcessedEventRepositoryPort processedEventRepository,
            ObjectMapper objectMapper,
            BusinessMetricsPort businessMetrics) {
        this.customerReferenceRepository = customerReferenceRepository;
        this.processedEventRepository = processedEventRepository;
        this.objectMapper = objectMapper;
        this.businessMetrics = businessMetrics;
    }

    @Transactional
    public void processEvent(UUID eventId, String eventType, String payloadJson) {
        if (processedEventRepository.existsByEventId(eventId)) {
            log.debug("Event already processed: eventId={}", eventId);
            businessMetrics.incrementKafkaEventDuplicated();
            return;
        }

        switch (eventType) {
            case CustomerEventType.CREATED, CustomerEventType.UPDATED ->
                    upsertCustomer(readPayload(payloadJson, CustomerEventPayload.class));
            case CustomerEventType.DELETED ->
                    deactivateCustomer(readPayload(payloadJson, CustomerDeletedPayload.class).id());
            default -> throw new InvalidCustomerEventException("Unsupported event type: " + eventType);
        }

        processedEventRepository.markProcessed(eventId);
        businessMetrics.incrementKafkaEventProcessed(eventType);
        log.info("Event processed: eventId={} eventType={}", eventId, eventType);
    }

    private void upsertCustomer(CustomerEventPayload payload) {
        requireCustomerPayload(payload);
        CustomerReference reference = customerReferenceRepository.findById(payload.id())
                .orElseGet(CustomerReference::new);
        reference.setId(payload.id());
        reference.setName(payload.name());
        reference.setIdentification(payload.identification());
        reference.setActive(payload.active());
        reference.setSyncedAt(LocalDateTime.now());
        customerReferenceRepository.save(reference);
    }

    private void deactivateCustomer(Long customerId) {
        if (customerId == null) {
            throw new InvalidCustomerEventException("id: is required in CustomerDeleted");
        }
        customerReferenceRepository.findById(customerId).ifPresent(reference -> {
            reference.setActive(false);
            reference.setSyncedAt(LocalDateTime.now());
            customerReferenceRepository.save(reference);
        });
    }

    private <T> T readPayload(String payloadJson, Class<T> type) {
        try {
            T payload = payloadJson == null ? null : objectMapper.readValue(payloadJson, type);
            if (payload == null) {
                throw new InvalidCustomerEventException("Empty payload");
            }
            return payload;
        } catch (JsonProcessingException ex) {
            throw new InvalidCustomerEventException("Malformed payload", ex);
        }
    }

    private void requireCustomerPayload(CustomerEventPayload payload) {
        if (payload.id() == null || payload.name() == null || payload.name().isBlank()
                || payload.identification() == null || payload.identification().isBlank()
                || payload.active() == null) {
            throw new InvalidCustomerEventException("Incomplete CustomerCreated/CustomerUpdated payload");
        }
    }
}
