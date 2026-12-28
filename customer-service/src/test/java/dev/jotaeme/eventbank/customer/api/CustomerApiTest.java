package dev.jotaeme.eventbank.customer.api;

import dev.jotaeme.eventbank.customer.PostgresTestConfiguration;
import dev.jotaeme.eventbank.customer.application.event.CustomerEventType;
import dev.jotaeme.eventbank.customer.infrastructure.persistence.CustomerJpaRepository;
import dev.jotaeme.eventbank.customer.infrastructure.persistence.OutboxEventJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CustomerApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerJpaRepository customerRepository;

    @Autowired
    private OutboxEventJpaRepository outboxRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldCreateListUpdateAndDeleteCustomer() throws Exception {
        String createBody = """
                {
                  "name": "Jose Lema",
                  "identification": "1234567890",
                  "address": "12 Main Street",
                  "phone": "098254785",
                  "password": "1234",
                  "active": true
                }
                """;

        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Jose Lema"))
                .andExpect(jsonPath("$.data.active").value(true));

        var saved = customerRepository.findByIdentification("1234567890").orElseThrow();
        assertThat(passwordEncoder.matches("1234", saved.getPassword())).isTrue();

        var outboxEvents = outboxRepository.findAll();
        assertThat(outboxEvents).hasSize(1);
        assertThat(outboxEvents.getFirst().getEventType()).isEqualTo(CustomerEventType.CREATED);
        assertThat(outboxEvents.getFirst().getPayload().get("name")).isEqualTo("Jose Lema");
        assertThat(outboxEvents.getFirst().getPublishedAt()).isNull();

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(1)));

        String updateBody = """
                {
                  "name": "Jose Lema Updated",
                  "identification": "1234567890",
                  "address": "12 Main Street",
                  "phone": "098254785",
                  "password": "",
                  "active": true
                }
                """;

        mockMvc.perform(put("/api/customers/{id}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Jose Lema Updated"));

        assertThat(outboxRepository.findAll()).hasSize(2);
        assertThat(outboxRepository.findAll().getLast().getEventType()).isEqualTo(CustomerEventType.UPDATED);

        assertThat(passwordEncoder.matches("1234", customerRepository.findById(saved.getId()).orElseThrow().getPassword()))
                .isTrue();

        mockMvc.perform(delete("/api/customers/{id}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        assertThat(outboxRepository.findAll()).hasSize(3);
        assertThat(outboxRepository.findAll().getLast().getEventType()).isEqualTo(CustomerEventType.DELETED);
    }

    @Test
    void shouldPersistCorrelationIdInOutbox() throws Exception {
        UUID correlationId = UUID.randomUUID();
        String createBody = """
                {
                  "name": "Marianela Montalvo",
                  "identification": "0987654321",
                  "address": "34 Park Avenue",
                  "phone": "0987654321",
                  "password": "1234",
                  "active": true
                }
                """;

        mockMvc.perform(post("/api/customers")
                        .header("X-Correlation-Id", correlationId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated());

        var outboxEvent = outboxRepository.findAll().getFirst();
        assertThat(outboxEvent.getCorrelationId()).isEqualTo(correlationId);
        assertThat(outboxEvent.getEventType()).isEqualTo(CustomerEventType.CREATED);
    }

    @Test
    void shouldReturn409WhenIdentificationIsDuplicated() throws Exception {
        String body = """
                {
                  "name": "Customer A",
                  "identification": "9999999999",
                  "address": "56 Oak Street",
                  "phone": "099999999",
                  "password": "1234",
                  "active": true
                }
                """;

        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CUSTOMER_DUPLICATE"));
    }
}
