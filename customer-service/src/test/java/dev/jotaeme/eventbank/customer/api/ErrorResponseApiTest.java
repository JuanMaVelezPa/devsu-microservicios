package dev.jotaeme.eventbank.customer.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.jotaeme.eventbank.customer.PostgresTestConfiguration;
import dev.jotaeme.eventbank.customer.application.port.CustomerRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
            {"name":"Jose Lema","identification":"1234567890","address":"12 Main Street","phone":"098254785","password":"1234","active":true}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoSpyBean
    private CustomerRepositoryPort customerRepository;

    @ParameterizedTest
    @CsvSource({"name,100", "identification,20", "address,255", "phone,20", "gender,20"})
    void shouldReturn400WhenFieldIsLongerThanItsColumn(String field, int maxLength) throws Exception {
        ObjectNode body = (ObjectNode) new ObjectMapper().readTree(VALID_BODY);

        create(body.put(field, "x".repeat(maxLength + 1)).toString())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.message", startsWith(field + ":")));

        create(body.put(field, "x".repeat(maxLength)).toString())
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/customers/abc", "/api/customers?page=abc"})
    void shouldReturn400WhenParameterIsInvalid(String url) throws Exception {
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
        mockMvc.perform(patch("/api/customers/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.error.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void shouldReturn415WhenContentTypeIsNotSupported() throws Exception {
        mockMvc.perform(post("/api/customers").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void shouldReturn409WhenTheUniqueConstraintFails() throws Exception {
        create(VALID_BODY).andExpect(status().isCreated());
        // Two simultaneous requests can both pass this check; the database rejects the second one
        doReturn(false).when(customerRepository).existsByIdentification(any());

        create(VALID_BODY)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CUSTOMER_DUPLICATE"));
    }

    @Test
    void shouldNotReportOtherIntegrityErrorsAsDuplicates() throws Exception {
        doThrow(new DataIntegrityViolationException("value too long")).when(customerRepository).save(any());

        create(VALID_BODY)
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("INTERNAL_ERROR"));
    }

    private ResultActions create(String body) throws Exception {
        return postJson("/api/customers", body);
    }

    private ResultActions postJson(String url, String body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
