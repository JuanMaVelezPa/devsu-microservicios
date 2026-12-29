package dev.jotaeme.eventbank.account.infrastructure.messaging;

import dev.jotaeme.eventbank.account.PostgresTestConfiguration;
import dev.jotaeme.eventbank.account.application.event.CustomerEventType;
import dev.jotaeme.eventbank.account.application.port.ProcessedEventRepositoryPort;
import dev.jotaeme.eventbank.account.infrastructure.persistence.CustomerReferenceJpaRepository;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 1, topics = "eventbank.customer.events")
@TestPropertySource(properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.kafka.listener.auto-startup=true",
        "eventbank.kafka.retry-initial-interval-ms=50"
})
class CustomerEventErrorHandlingIntegrationTest {

    private static final String TOPIC = "eventbank.customer.events";
    private static final String DEAD_LETTER_TOPIC = "eventbank.customer.events.dlt";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private EmbeddedKafkaBroker broker;

    @Autowired
    private CustomerReferenceJpaRepository customerReferenceRepository;

    // First call of every processing attempt, so its calls count the attempts
    @MockitoSpyBean
    private ProcessedEventRepositoryPort processedEventRepository;

    @ParameterizedTest
    @ValueSource(strings = {"{not json", "null", "{\"id\":20}"})
    void shouldDeadLetterInvalidPayloadWithoutRetriesAndContinue(String payload) throws Exception {
        UUID badEventId = UUID.randomUUID();
        String key = send(badEventId, CustomerEventType.CREATED, payload);
        long nextCustomerId = sendValidEvent(UUID.randomUUID());

        assertThat(awaitDeadLetter(key).value()).isEqualTo(payload);
        awaitCustomer(nextCustomerId);
        verify(processedEventRepository, times(1)).existsByEventId(badEventId);
    }

    @Test
    void shouldDeadLetterUnknownEventTypeWithoutRetries() throws Exception {
        UUID eventId = UUID.randomUUID();
        String key = send(eventId, "CustomerMerged", "{\"id\":1}");

        awaitDeadLetter(key);
        verify(processedEventRepository, times(1)).existsByEventId(eventId);
    }

    @Test
    void shouldDeadLetterEventWithMissingOrInvalidHeaders() throws Exception {
        String withoutHeaders = UUID.randomUUID().toString();
        kafkaTemplate.send(TOPIC, withoutHeaders, "{\"id\":1}").get();

        ProducerRecord<String, String> badId = new ProducerRecord<>(TOPIC, UUID.randomUUID().toString(), "{\"id\":1}");
        addHeader(badId, "eventId", "not-a-uuid");
        addHeader(badId, "eventType", CustomerEventType.DELETED);
        kafkaTemplate.send(badId).get();

        awaitDeadLetter(withoutHeaders);
        awaitDeadLetter(badId.key());
    }

    @Test
    void shouldRetryTransientFailureAndProcessTheEvent() throws Exception {
        UUID eventId = UUID.randomUUID();
        doThrow(new TransientDataAccessResourceException("database down"))
                .doThrow(new TransientDataAccessResourceException("database down"))
                .doCallRealMethod()
                .when(processedEventRepository).existsByEventId(eventId);

        long customerId = sendValidEvent(eventId);

        awaitCustomer(customerId);
        verify(processedEventRepository, times(3)).existsByEventId(eventId);
    }

    @Test
    void shouldDeadLetterAfterThreeRetries() throws Exception {
        UUID eventId = UUID.randomUUID();
        doThrow(new TransientDataAccessResourceException("database down"))
                .when(processedEventRepository).existsByEventId(eventId);

        String key = send(eventId, CustomerEventType.DELETED, "{\"id\":1}");

        ConsumerRecord<String, String> deadLetter = awaitDeadLetter(key);
        assertThat(new String(deadLetter.headers().lastHeader("eventId").value(), StandardCharsets.UTF_8))
                .isEqualTo(eventId.toString());
        verify(processedEventRepository, times(4)).existsByEventId(eventId);
    }

    private long sendValidEvent(UUID eventId) throws Exception {
        long customerId = Math.abs(eventId.getMostSignificantBits());
        String identification = eventId.toString().substring(0, 18);
        send(eventId, CustomerEventType.CREATED, """
                {"id":%d,"name":"Valid Customer","identification":"%s","active":true}
                """.formatted(customerId, identification));
        return customerId;
    }

    private String send(UUID eventId, String eventType, String payload) throws Exception {
        ProducerRecord<String, String> record = new ProducerRecord<>(TOPIC, UUID.randomUUID().toString(), payload);
        addHeader(record, "eventId", eventId.toString());
        addHeader(record, "eventType", eventType);
        kafkaTemplate.send(record).get();
        return record.key();
    }

    private static void addHeader(ProducerRecord<String, String> record, String name, String value) {
        record.headers().add(name, value.getBytes(StandardCharsets.UTF_8));
    }

    private void awaitCustomer(long customerId) {
        await().atMost(TIMEOUT).untilAsserted(() ->
                assertThat(customerReferenceRepository.findById(customerId)).isPresent());
    }

    private ConsumerRecord<String, String> awaitDeadLetter(String key) {
        var props = KafkaTestUtils.consumerProps(broker, UUID.randomUUID().toString(), false);
        var factory = new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(), new StringDeserializer());
        List<ConsumerRecord<String, String>> found = new ArrayList<>();
        try (Consumer<String, String> consumer = factory.createConsumer()) {
            consumer.subscribe(List.of(DEAD_LETTER_TOPIC));
            await().atMost(TIMEOUT).until(() -> {
                consumer.poll(Duration.ofMillis(200)).forEach(record -> {
                    if (key.equals(record.key())) {
                        found.add(record);
                    }
                });
                return !found.isEmpty();
            });
        }
        return found.getFirst();
    }
}
