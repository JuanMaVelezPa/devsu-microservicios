package dev.jotaeme.eventbank.account.api;

import dev.jotaeme.eventbank.account.PostgresTestConfiguration;
import dev.jotaeme.eventbank.account.domain.model.Account;
import dev.jotaeme.eventbank.account.domain.model.AccountStatus;
import dev.jotaeme.eventbank.account.domain.model.AccountType;
import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import dev.jotaeme.eventbank.account.domain.model.Transaction;
import dev.jotaeme.eventbank.account.domain.model.TransactionType;
import dev.jotaeme.eventbank.account.infrastructure.persistence.AccountJpaRepository;
import dev.jotaeme.eventbank.account.infrastructure.persistence.CustomerReferenceJpaRepository;
import dev.jotaeme.eventbank.account.infrastructure.persistence.TransactionJpaRepository;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;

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
class ReportApiTest {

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
        seedTransactions();
    }

    @Test
    void shouldGenerateReportForOneCustomer() throws Exception {
        mockMvc.perform(get("/api/reports")
                        .param("from", "2022-02-01")
                        .param("to", "2022-02-28")
                        .param("customerName", "Marianela Montalvo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.customerName").value("Marianela Montalvo"))
                .andExpect(jsonPath("$.data.from").value("2022-02-01"))
                .andExpect(jsonPath("$.data.to").value("2022-02-28"))
                .andExpect(jsonPath("$.data.accounts", hasSize(2)))
                .andExpect(jsonPath("$.data.accounts[0].accountNumber").value("225487"))
                .andExpect(jsonPath("$.data.accounts[0].currentBalance").value(700))
                .andExpect(jsonPath("$.data.accounts[0].transactions", hasSize(1)))
                .andExpect(jsonPath("$.data.accounts[0].transactions[0].date").value("2022-02-10T10:00:00"))
                .andExpect(jsonPath("$.data.accounts[0].transactions[0].amount").value(600))
                .andExpect(jsonPath("$.data.accounts[0].transactions[0].balanceAfter").value(700))
                .andExpect(jsonPath("$.data.accounts[1].accountNumber").value("496825"))
                .andExpect(jsonPath("$.data.accounts[1].currentBalance").value(0))
                .andExpect(jsonPath("$.data.accounts[1].transactions", hasSize(1)))
                .andExpect(jsonPath("$.data.accounts[1].transactions[0].date").value("2022-02-08T08:30:00"))
                .andExpect(jsonPath("$.data.accounts[1].transactions[0].amount").value(-540))
                .andExpect(jsonPath("$.data.accounts[1].transactions[0].balanceAfter").value(0));
    }

    @Test
    void shouldTrimCustomerNameAndRequireExactCase() throws Exception {
        mockMvc.perform(get("/api/reports")
                        .param("from", "2022-02-01")
                        .param("to", "2022-02-28")
                        .param("customerName", "  Marianela Montalvo  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customerName").value("Marianela Montalvo"))
                .andExpect(jsonPath("$.data.accounts", hasSize(2)));

        mockMvc.perform(get("/api/reports")
                        .param("from", "2022-02-01")
                        .param("to", "2022-02-28")
                        .param("customerName", "marianela montalvo"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("CUSTOMER_NOT_FOUND"));
    }

    @Test
    void shouldIncludeAccountsWithoutTransactionsInRange() throws Exception {
        mockMvc.perform(get("/api/reports")
                        .param("from", "2022-02-01")
                        .param("to", "2022-02-28")
                        .param("customerName", "Jose Lema"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accounts", hasSize(2)))
                .andExpect(jsonPath("$.data.accounts[0].accountNumber").value("478758"))
                .andExpect(jsonPath("$.data.accounts[0].transactions", hasSize(1)))
                .andExpect(jsonPath("$.data.accounts[1].accountNumber").value("585545"))
                .andExpect(jsonPath("$.data.accounts[1].transactions", hasSize(0)));
    }

    @Test
    void shouldReturn404WhenCustomerNotFound() throws Exception {
        mockMvc.perform(get("/api/reports")
                        .param("from", "2022-02-01")
                        .param("to", "2022-02-28")
                        .param("customerName", "Missing Customer"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("CUSTOMER_NOT_FOUND"));
    }

    @Test
    void shouldRunFullFlowThroughTheApi() throws Exception {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();
        customerReferenceRepository.deleteAll();

        createCustomerViaApi();
        createAccountsViaApi();
        createTransactionsViaApi();

        mockMvc.perform(get("/api/reports")
                        .param("from", "2022-02-01")
                        .param("to", "2022-02-28")
                        .param("customerName", "Marianela Montalvo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accounts[0].accountNumber").value("225487"))
                .andExpect(jsonPath("$.data.accounts[0].currentBalance").value(700))
                .andExpect(jsonPath("$.data.accounts[1].accountNumber").value("496825"))
                .andExpect(jsonPath("$.data.accounts[1].currentBalance").value(0));
    }

    private void seedCustomersAndAccounts() {
        saveReference(1L, "Jose Lema", "1234567890");
        saveReference(2L, "Marianela Montalvo", "0987654321");
        saveReference(3L, "Juan Osorio", "1122334455");

        saveAccount(1L, "478758", AccountType.SAVINGS, new BigDecimal("1425"));
        saveAccount(2L, "225487", AccountType.CHECKING, new BigDecimal("700"));
        saveAccount(3L, "495878", AccountType.SAVINGS, new BigDecimal("150"));
        saveAccount(2L, "496825", AccountType.SAVINGS, BigDecimal.ZERO);
        saveAccount(1L, "585545", AccountType.CHECKING, new BigDecimal("1000"));
    }

    private void seedTransactions() {
        saveTransaction("478758", LocalDateTime.of(2022, 2, 1, 9, 0, 0), TransactionType.WITHDRAWAL, new BigDecimal("-575"), new BigDecimal("1425"));
        saveTransaction("225487", LocalDateTime.of(2022, 2, 10, 10, 0, 0), TransactionType.DEPOSIT, new BigDecimal("600"), new BigDecimal("700"));
        saveTransaction("495878", LocalDateTime.of(2022, 2, 5, 11, 0, 0), TransactionType.DEPOSIT, new BigDecimal("150"), new BigDecimal("150"));
        saveTransaction("496825", LocalDateTime.of(2022, 2, 8, 8, 30, 0), TransactionType.WITHDRAWAL, new BigDecimal("-540"), BigDecimal.ZERO);
    }

    private void createCustomerViaApi() throws Exception {
        saveReference(1L, "Jose Lema", "1234567890");
        saveReference(2L, "Marianela Montalvo", "0987654321");
        saveReference(3L, "Juan Osorio", "1122334455");
    }

    private void createAccountsViaApi() throws Exception {
        createAccount(1, "478758", "SAVINGS", 2000);
        createAccount(2, "225487", "CHECKING", 100);
        createAccount(3, "495878", "SAVINGS", 0);
        createAccount(2, "496825", "SAVINGS", 540);
        createAccount(1, "585545", "CHECKING", 1000);
    }

    private void createTransactionsViaApi() throws Exception {
        registerTransaction("478758", -575, "2022-02-01T09:00:00");
        registerTransaction("225487", 600, "2022-02-10T10:00:00");
        registerTransaction("495878", 150, "2022-02-05T11:00:00");
        registerTransaction("496825", -540, "2022-02-08T08:30:00");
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

    private void registerTransaction(String accountNumber, int amount, String date) throws Exception {
        String body = """
                {
                  "accountNumber": "%s",
                  "amount": %d,
                  "date": "%s"
                }
                """.formatted(accountNumber, amount, date);

        mockMvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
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

    private void saveTransaction(
            String accountNumber,
            LocalDateTime date,
            TransactionType type,
            BigDecimal amount,
            BigDecimal balanceAfter) {
        Account account = accountRepository.findByAccountNumber(accountNumber).orElseThrow();
        Transaction transaction = new Transaction();
        transaction.setAccountId(account.getId());
        transaction.setDate(date);
        transaction.setType(type);
        transaction.setAmount(amount);
        transaction.setBalanceAfter(balanceAfter);
        transactionRepository.save(transaction);
    }
}
