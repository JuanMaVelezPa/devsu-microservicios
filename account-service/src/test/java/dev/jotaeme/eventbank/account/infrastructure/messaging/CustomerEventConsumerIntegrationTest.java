package dev.jotaeme.eventbank.account.infrastructure.messaging;

import dev.jotaeme.eventbank.account.PostgresTestConfiguration;
import dev.jotaeme.eventbank.account.application.event.CustomerEventType;
import dev.jotaeme.eventbank.account.infrastructure.config.EventBankProperties;
import dev.jotaeme.eventbank.account.infrastructure.persistence.CustomerReferenceJpaRepository;
import dev.jotaeme.eventbank.account.infrastructure.persistence.ProcessedEventJpaRepository;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 1, topics = "eventbank.customer.events")
@TestPropertySource(properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.kafka.listener.auto-startup=true"
})
class CustomerEventConsumerIntegrationTest {

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private EventBankProperties eventBankProperties;

    @Autowired
    private CustomerReferenceJpaRepository customerReferenceRepository;

    @Autowired
    private ProcessedEventJpaRepository processedEventRepository;

    @Test
    void shouldConsumeKafkaEventAndPersistCustomerReference() throws Exception {
        UUID eventId = UUID.randomUUID();
        String payload = """
                {"id":10,"name":"Kafka Customer","identification":"5555555555","active":true}
                """;

        ProducerRecord<String, String> record = new ProducerRecord<>(
                eventBankProperties.getKafka().getTopicCustomerEvents(),
                "10",
                payload
        );
        record.headers().add("eventId", eventId.toString().getBytes(StandardCharsets.UTF_8));
        record.headers().add("eventType", CustomerEventType.CREATED.getBytes(StandardCharsets.UTF_8));
        record.headers().add("correlationId", UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8));

        kafkaTemplate.send(record).get();

        for (int attempt = 0; attempt < 20 && customerReferenceRepository.findById(10L).isEmpty(); attempt++) {
            Thread.sleep(500);
        }

        assertThat(customerReferenceRepository.findById(10L)).isPresent();
        assertThat(processedEventRepository.existsById(eventId)).isTrue();

        var reference = customerReferenceRepository.findById(10L).orElseThrow();
        assertThat(reference.getName()).isEqualTo("Kafka Customer");
        assertThat(reference.getIdentification()).isEqualTo("5555555555");
    }
}
