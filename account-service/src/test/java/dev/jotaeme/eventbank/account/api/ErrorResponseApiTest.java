package dev.jotaeme.eventbank.account.api;

import dev.jotaeme.eventbank.account.PostgresTestConfiguration;
import dev.jotaeme.eventbank.account.application.port.AccountRepositoryPort;
import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import dev.jotaeme.eventbank.account.infrastructure.persistence.CustomerReferenceJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ErrorResponseApiTest {

    private static final String VALID_BODY = """
            {"customerId":1,"accountNumber":"478758","accountType":"SAVINGS","initialBalance":2000}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoSpyBean
    private AccountRepositoryPort accountRepository;

    @Autowired
    private CustomerReferenceJpaRepository customerReferenceRepository;

    @BeforeEach
    void saveCustomer() {
        CustomerReference customer = new CustomerReference();
        customer.setId(1L);
        customer.setName("Jose Lema");
        customer.setIdentification("1234567890");
        customer.setActive(true);
        customerReferenceRepository.save(customer);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "\"accountNumber\":\"123456789012345678901234567890\",\"initialBalance\":0",
            "\"accountNumber\":\"1\",\"initialBalance\":10000000000",
            "\"accountNumber\":\"1\",\"initialBalance\":0.001",
            "\"accountNumber\":\"1\",\"initialBalance\":-1"
    })
    void shouldReturn400WhenAccountFieldDoesNotFitItsColumn(String fields) throws Exception {
        create("{\"customerId\":1,\"accountType\":\"SAVINGS\"," + fields + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "\"accountNumber\":\"123456789012345678901\",\"amount\":1",
            "\"accountNumber\":\"478758\",\"amount\":10000000000",
            "\"accountNumber\":\"478758\",\"amount\":0.001"
    })
    void shouldReturn400WhenTransactionFieldDoesNotFitItsColumn(String fields) throws Exception {
        create(VALID_BODY).andExpect(status().isCreated());

        postJson("/api/transactions", "{" + fields + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void shouldReturn400WhenDepositExceedsTheMaximumBalance() throws Exception {
        create(VALID_BODY).andExpect(status().isCreated());

        postJson("/api/transactions", "{\"accountNumber\":\"478758\",\"amount\":9999999999.99}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/accounts/abc",
            "/api/reports?from=2026-01-01&to=2026-01-31",
            "/api/reports?customerId=1&from=yesterday&to=2026-01-31"
    })
    void shouldReturn400WhenParameterIsMissingOrInvalid(String url) throws Exception {
        mockMvc.perform(get(url))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{not json", "", "[]"})
    void shouldReturn400WhenBodyIsMalformed(String body) throws Exception {
        create(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void shouldReturn404WhenUrlDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.correlationId").isNotEmpty());
    }

    @Test
    void shouldReturn405WhenMethodIsNotSupported() throws Exception {
        mockMvc.perform(delete("/api/accounts/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.error.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void shouldReturn415WhenContentTypeIsNotSupported() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void shouldReturn409WhenTheUniqueConstraintFails() throws Exception {
        create(VALID_BODY).andExpect(status().isCreated());
        // Two simultaneous requests can both pass this check; the database rejects the second one
        doReturn(false).when(accountRepository).existsByAccountNumber(any());

        create(VALID_BODY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_DUPLICATE"));
    }

    @Test
    void shouldNotReportOtherIntegrityErrorsAsDuplicates() throws Exception {
        doThrow(new DataIntegrityViolationException("value too long")).when(accountRepository).save(any());

        create(VALID_BODY)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("INTERNAL_ERROR"));
    }

    private ResultActions create(String body) throws Exception {
        return postJson("/api/accounts", body);
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
