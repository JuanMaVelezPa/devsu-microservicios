package dev.jotaeme.eventbank.account.api;

import dev.jotaeme.eventbank.account.PostgresTestConfiguration;
import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import dev.jotaeme.eventbank.account.infrastructure.persistence.AccountJpaRepository;
import dev.jotaeme.eventbank.account.infrastructure.persistence.CustomerReferenceJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AccountApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerReferenceJpaRepository customerReferenceRepository;

    @Autowired
    private AccountJpaRepository accountRepository;

    @BeforeEach
    void cleanDatabase() {
        accountRepository.deleteAll();
        customerReferenceRepository.deleteAll();
        seedCustomers();
    }

    @Test
    void shouldCreateListGetAndUpdateAccount() throws Exception {
        String createBody = """
                {
                  "customerId": 1,
                  "accountNumber": "478758",
                  "accountType": "SAVINGS",
                  "initialBalance": 2000,
                  "status": "ACTIVE"
                }
                """;

        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accountNumber").value("478758"))
                .andExpect(jsonPath("$.data.balance").value(2000))
                .andExpect(jsonPath("$.data.customerId").value(1));

        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(1)));

        var saved = accountRepository.findAll().getFirst();

        mockMvc.perform(get("/api/accounts/{id}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountType").value("SAVINGS"));

        String updateBody = """
                {
                  "accountType": "CHECKING",
                  "status": "INACTIVE"
                }
                """;

        mockMvc.perform(put("/api/accounts/{id}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountType").value("CHECKING"))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"))
                .andExpect(jsonPath("$.data.balance").value(2000));
    }

    @Test
    void shouldCreateSeveralAccounts() throws Exception {
        createAccount(1, "478758", "SAVINGS", 2000);
        createAccount(2, "225487", "CHECKING", 100);
        createAccount(3, "495878", "SAVINGS", 0);
        createAccount(2, "496825", "SAVINGS", 540);
        createAccount(1, "585545", "CHECKING", 1000);

        mockMvc.perform(get("/api/accounts?size=100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(5)))
                .andExpect(jsonPath("$.data.totalElements").value(5));
    }

    @Test
    void shouldReturn422WhenCustomerReferenceNotFound() throws Exception {
        String body = """
                {
                  "customerId": 999,
                  "accountNumber": "111111",
                  "accountType": "SAVINGS",
                  "initialBalance": 100
                }
                """;

        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.code").value("CUSTOMER_NOT_FOUND"));
    }

    @Test
    void shouldReturn422WhenCustomerIsInactive() throws Exception {
        CustomerReference inactive = customerReferenceRepository.findById(1L).orElseThrow();
        inactive.setActive(false);
        customerReferenceRepository.save(inactive);

        String body = """
                {
                  "customerId": 1,
                  "accountNumber": "111111",
                  "accountType": "SAVINGS",
                  "initialBalance": 100
                }
                """;

        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.code").value("CUSTOMER_INACTIVE"));
    }

    @Test
    void shouldReturn409WhenAccountNumberIsDuplicated() throws Exception {
        String body = """
                {
                  "customerId": 1,
                  "accountNumber": "478758",
                  "accountType": "SAVINGS",
                  "initialBalance": 2000
                }
                """;

        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_DUPLICATE"));
    }

    private void createAccount(long customerId, String accountNumber, String accountType, int initialBalance)
            throws Exception {
        String body = """
                {
                  "customerId": %d,
                  "accountNumber": "%s",
                  "accountType": "%s",
                  "initialBalance": %d
                }
                """.formatted(customerId, accountNumber, accountType, initialBalance);

        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    private void seedCustomers() {
        saveReference(1L, "Jose Lema", "1234567890", true);
        saveReference(2L, "Marianela Montalvo", "0987654321", true);
        saveReference(3L, "Juan Osorio", "1122334455", true);
    }

    private void saveReference(Long id, String name, String identification, boolean active) {
        CustomerReference reference = new CustomerReference();
        reference.setId(id);
        reference.setName(name);
        reference.setIdentification(identification);
        reference.setActive(active);
        customerReferenceRepository.save(reference);
    }
}
