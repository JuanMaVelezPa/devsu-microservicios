package dev.jotaeme.eventbank.account.api;

import dev.jotaeme.eventbank.account.PostgresTestConfiguration;
import dev.jotaeme.eventbank.account.domain.model.Account;
import dev.jotaeme.eventbank.account.domain.model.AccountStatus;
import dev.jotaeme.eventbank.account.domain.model.AccountType;
import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import dev.jotaeme.eventbank.account.infrastructure.persistence.AccountJpaRepository;
import dev.jotaeme.eventbank.account.infrastructure.persistence.CustomerReferenceJpaRepository;
import dev.jotaeme.eventbank.account.infrastructure.persistence.TransactionJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TransactionApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerReferenceJpaRepository customerReferenceRepository;

    @Autowired
    private AccountJpaRepository accountRepository;

    @Autowired
    private TransactionJpaRepository transactionRepository;

    @BeforeEach
    void cleanDatabase() {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();
        customerReferenceRepository.deleteAll();
        seedCustomersAndAccounts();
    }

    @Test
    void shouldRegisterDepositAndWithdrawalUpdatingBalance() throws Exception {
        registerTransaction("478758", -575, "2022-02-01T09:00:00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$.data.amount").value(-575))
                .andExpect(jsonPath("$.data.balanceAfter").value(1425));

        assertThat(accountRepository.findByAccountNumber("478758").orElseThrow().getBalance())
                .isEqualByComparingTo(new BigDecimal("1425"));

        registerTransaction("225487", 600, "2022-02-10T10:00:00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("DEPOSIT"))
                .andExpect(jsonPath("$.data.balanceAfter").value(700));

        mockMvc.perform(get("/api/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(2)));
    }

    @Test
    void shouldRegisterTransactionsOnSeveralAccounts() throws Exception {
        registerTransaction("478758", -575, "2022-02-01T09:00:00").andExpect(status().isCreated());
        registerTransaction("225487", 600, "2022-02-10T10:00:00").andExpect(status().isCreated());
        registerTransaction("495878", 150, "2022-02-05T11:00:00").andExpect(status().isCreated());
        registerTransaction("496825", -540, "2022-02-08T08:30:00").andExpect(status().isCreated());

        assertThat(accountRepository.findByAccountNumber("478758").orElseThrow().getBalance())
                .isEqualByComparingTo(new BigDecimal("1425"));
        assertThat(accountRepository.findByAccountNumber("225487").orElseThrow().getBalance())
                .isEqualByComparingTo(new BigDecimal("700"));
        assertThat(accountRepository.findByAccountNumber("495878").orElseThrow().getBalance())
                .isEqualByComparingTo(new BigDecimal("150"));
        assertThat(accountRepository.findByAccountNumber("496825").orElseThrow().getBalance())
                .isEqualByComparingTo(BigDecimal.ZERO);

        mockMvc.perform(get("/api/transactions?size=100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(4));
    }

    @Test
    void shouldReturn422WhenFundsAreInsufficientAndStoreNothing() throws Exception {
        BigDecimal initialBalance = accountRepository.findByAccountNumber("496825").orElseThrow().getBalance();

        registerTransaction("496825", -541, "2022-02-08T08:30:00")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.code").value("INSUFFICIENT_FUNDS"))
                .andExpect(jsonPath("$.error.message").value("Insufficient funds"));

        assertThat(transactionRepository.count()).isZero();
        assertThat(accountRepository.findByAccountNumber("496825").orElseThrow().getBalance())
                .isEqualByComparingTo(initialBalance);
    }

    @ParameterizedTest
    @ValueSource(ints = {100, -100})
    void shouldReturn422WhenAccountIsInactiveAndStoreNothing(int amount) throws Exception {
        Account account = accountRepository.findByAccountNumber("478758").orElseThrow();
        account.setStatus(AccountStatus.INACTIVE);
        accountRepository.save(account);

        registerTransaction("478758", amount, "2022-02-08T08:30:00")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_INACTIVE"));

        assertNothingChanged("478758", "2000");
    }

    @ParameterizedTest
    @ValueSource(ints = {100, -100})
    void shouldReturn422WhenCustomerIsInactiveAndStoreNothing(int amount) throws Exception {
        CustomerReference customer = customerReferenceRepository.findById(1L).orElseThrow();
        customer.setActive(false);
        customerReferenceRepository.save(customer);

        registerTransaction("478758", amount, "2022-02-08T08:30:00")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.code").value("CUSTOMER_INACTIVE"));

        assertNothingChanged("478758", "2000");
    }

    @Test
    void shouldReturn404WhenAccountNotFound() throws Exception {
        registerTransaction("000000", 100, "2022-02-01T12:00:00")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_NOT_FOUND"));
    }

    @Test
    void shouldReturn400WhenAmountIsZero() throws Exception {
        String body = """
                {
                  "accountNumber": "478758",
                  "amount": 0,
                  "date": "2022-02-01T12:00:00"
                }
                """;

        mockMvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    private void assertNothingChanged(String accountNumber, String balance) {
        assertThat(transactionRepository.count()).isZero();
        assertThat(accountRepository.findByAccountNumber(accountNumber).orElseThrow().getBalance())
                .isEqualByComparingTo(balance);
    }

    private org.springframework.test.web.servlet.ResultActions registerTransaction(
            String accountNumber, int amount, String date) throws Exception {
        String body = """
                {
                  "accountNumber": "%s",
                  "amount": %d,
                  "date": "%s"
                }
                """.formatted(accountNumber, amount, date);

        return mockMvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void seedCustomersAndAccounts() {
        saveReference(1L, "Jose Lema", "1234567890");
        saveReference(2L, "Marianela Montalvo", "0987654321");
        saveReference(3L, "Juan Osorio", "1122334455");

        saveAccount(1L, "478758", AccountType.SAVINGS, new BigDecimal("2000"));
        saveAccount(2L, "225487", AccountType.CHECKING, new BigDecimal("100"));
        saveAccount(3L, "495878", AccountType.SAVINGS, BigDecimal.ZERO);
        saveAccount(2L, "496825", AccountType.SAVINGS, new BigDecimal("540"));
    }

    private void saveReference(Long id, String name, String identification) {
        CustomerReference reference = new CustomerReference();
        reference.setId(id);
        reference.setName(name);
        reference.setIdentification(identification);
        reference.setActive(true);
        customerReferenceRepository.save(reference);
    }

    private void saveAccount(Long customerId, String accountNumber, AccountType accountType, BigDecimal balance) {
        Account account = new Account();
        account.setCustomerId(customerId);
        account.setAccountNumber(accountNumber);
        account.setAccountType(accountType);
        account.setBalance(balance);
        account.setStatus(AccountStatus.ACTIVE);
        accountRepository.save(account);
    }
}
