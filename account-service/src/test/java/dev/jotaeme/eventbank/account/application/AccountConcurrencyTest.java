package dev.jotaeme.eventbank.account.application;

import dev.jotaeme.eventbank.account.PostgresTestConfiguration;
import dev.jotaeme.eventbank.account.application.dto.AccountUpdateCommand;
import dev.jotaeme.eventbank.account.application.dto.TransactionCommand;
import dev.jotaeme.eventbank.account.domain.model.Account;
import dev.jotaeme.eventbank.account.domain.model.AccountStatus;
import dev.jotaeme.eventbank.account.domain.model.AccountType;
import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import dev.jotaeme.eventbank.account.infrastructure.persistence.AccountJpaRepository;
import dev.jotaeme.eventbank.account.infrastructure.persistence.CustomerReferenceJpaRepository;
import dev.jotaeme.eventbank.account.infrastructure.persistence.TransactionJpaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

// Not @Transactional: every operation must commit in its own transaction
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@ActiveProfiles("test")
class AccountConcurrencyTest {

    private static final String ACCOUNT_NUMBER = "777001";
    private static final int THREADS = 20;
    private static final int DEPOSITS = 200;

    @Autowired
    private TransactionApplicationService transactionService;

    @Autowired
    private AccountApplicationService accountService;

    @Autowired
    private AccountJpaRepository accountRepository;

    @Autowired
    private TransactionJpaRepository transactionRepository;

    @Autowired
    private CustomerReferenceJpaRepository customerReferenceRepository;

    private Long accountId;

    @BeforeEach
    void createAccount() {
        cleanDatabase();

        CustomerReference customer = new CustomerReference();
        customer.setId(1L);
        customer.setName("Jose Lema");
        customer.setIdentification("1234567890");
        customer.setActive(true);
        customerReferenceRepository.save(customer);

        Account account = new Account();
        account.setCustomerId(1L);
        account.setAccountNumber(ACCOUNT_NUMBER);
        account.setAccountType(AccountType.SAVINGS);
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(AccountStatus.ACTIVE);
        accountId = accountRepository.save(account).getId();
    }

    @AfterEach
    void cleanDatabase() {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();
        customerReferenceRepository.deleteAll();
    }

    @Test
    void shouldKeepEveryConcurrentDeposit() throws Exception {
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < DEPOSITS; i++) {
            tasks.add(this::deposit);
        }

        runConcurrently(tasks);

        assertThat(currentBalance()).isEqualByComparingTo("2000");
        assertThat(transactionRepository.count()).isEqualTo(DEPOSITS);
    }

    @Test
    void shouldNotLoseDepositsWhenTheAccountIsUpdated() throws Exception {
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < DEPOSITS; i++) {
            AccountType type = i % 2 == 0 ? AccountType.CHECKING : AccountType.SAVINGS;
            tasks.add(this::deposit);
            tasks.add(() -> accountService.update(accountId, new AccountUpdateCommand(type, AccountStatus.ACTIVE)));
        }

        runConcurrently(tasks);

        assertThat(currentBalance()).isEqualByComparingTo("2000");
    }

    private Object deposit() {
        return transactionService.register(new TransactionCommand(ACCOUNT_NUMBER, new BigDecimal("10"), null));
    }

    private BigDecimal currentBalance() {
        return accountRepository.findById(accountId).orElseThrow().getBalance();
    }

    private static void runConcurrently(List<Callable<Object>> tasks) throws Exception {
        try (var executor = Executors.newFixedThreadPool(THREADS)) {
            for (Future<Object> result : executor.invokeAll(tasks)) {
                result.get();
            }
        }
    }
}
