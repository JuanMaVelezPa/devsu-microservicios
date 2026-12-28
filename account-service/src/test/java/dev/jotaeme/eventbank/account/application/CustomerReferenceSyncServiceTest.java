package dev.jotaeme.eventbank.account.application;

import dev.jotaeme.eventbank.account.PostgresTestConfiguration;
import dev.jotaeme.eventbank.account.application.event.CustomerEventType;
import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import dev.jotaeme.eventbank.account.infrastructure.persistence.CustomerReferenceJpaRepository;
import dev.jotaeme.eventbank.account.infrastructure.persistence.ProcessedEventJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@ActiveProfiles("test")
@Transactional
class CustomerReferenceSyncServiceTest {

    @Autowired
    private CustomerReferenceSyncService syncService;

    @Autowired
    private CustomerReferenceJpaRepository customerReferenceRepository;

    @Autowired
    private ProcessedEventJpaRepository processedEventRepository;

    @BeforeEach
    void cleanDatabase() {
        processedEventRepository.deleteAll();
        customerReferenceRepository.deleteAll();
    }

    @Test
    void shouldUpsertAndDeactivateCustomerReference() {
        UUID createdEventId = UUID.randomUUID();
        String createPayload = """
                {"id":901,"name":"Jose Lema","identification":"1234567890","active":true}
                """;

        syncService.processEvent(createdEventId, CustomerEventType.CREATED, createPayload);

        CustomerReference reference = customerReferenceRepository.findById(901L).orElseThrow();
        assertThat(reference.getName()).isEqualTo("Jose Lema");
        assertThat(reference.isActive()).isTrue();
        assertThat(processedEventRepository.existsById(createdEventId)).isTrue();

        UUID updatedEventId = UUID.randomUUID();
        String updatePayload = """
                {"id":901,"name":"Jose Lema Updated","identification":"1234567890","active":true}
                """;
        syncService.processEvent(updatedEventId, CustomerEventType.UPDATED, updatePayload);

        assertThat(customerReferenceRepository.findById(901L).orElseThrow().getName())
                .isEqualTo("Jose Lema Updated");

        UUID deactivateEventId = UUID.randomUUID();
        String deactivatePayload = """
                {"id":901,"name":"Jose Lema","identification":"1234567890","active":false}
                """;
        syncService.processEvent(deactivateEventId, CustomerEventType.UPDATED, deactivatePayload);

        assertThat(customerReferenceRepository.findById(901L).orElseThrow().isActive()).isFalse();

        UUID deletedEventId = UUID.randomUUID();
        syncService.processEvent(deletedEventId, CustomerEventType.DELETED, "{\"id\":901}");

        assertThat(customerReferenceRepository.findById(901L).orElseThrow().isActive()).isFalse();
    }

    @Test
    void shouldIgnoreDuplicateEventId() {
        UUID eventId = UUID.randomUUID();
        String payload = """
                {"id":902,"name":"Marianela Montalvo","identification":"0987654321","active":true}
                """;

        syncService.processEvent(eventId, CustomerEventType.CREATED, payload);
        syncService.processEvent(eventId, CustomerEventType.CREATED, payload);

        assertThat(customerReferenceRepository.findAll()).hasSize(1);
        assertThat(processedEventRepository.count()).isEqualTo(1);
    }
}
