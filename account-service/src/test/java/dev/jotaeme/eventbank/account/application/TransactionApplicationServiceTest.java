package dev.jotaeme.eventbank.account.application;

import dev.jotaeme.eventbank.account.application.dto.TransactionCommand;
import dev.jotaeme.eventbank.account.application.port.AccountRepositoryPort;
import dev.jotaeme.eventbank.account.application.port.BusinessMetricsPort;
import dev.jotaeme.eventbank.account.application.port.CustomerReferenceRepositoryPort;
import dev.jotaeme.eventbank.account.application.port.TransactionRepositoryPort;
import dev.jotaeme.eventbank.account.domain.exception.InsufficientFundsException;
import dev.jotaeme.eventbank.account.domain.model.Account;
import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import dev.jotaeme.eventbank.account.domain.model.Transaction;
import dev.jotaeme.eventbank.account.domain.model.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionApplicationServiceTest {

    private static final Long CUSTOMER_ID = 1L;

    @Mock
    private TransactionRepositoryPort transactionRepository;

    @Mock
    private AccountRepositoryPort accountRepository;

    @Mock
    private CustomerReferenceRepositoryPort customerReferenceRepository;

    @Mock
    private BusinessMetricsPort businessMetrics;

    @InjectMocks
    private TransactionApplicationService transactionService;

    @BeforeEach
    void activeCustomer() {
        CustomerReference customer = new CustomerReference();
        customer.setId(CUSTOMER_ID);
        customer.setActive(true);
        when(customerReferenceRepository.findById(CUSTOMER_ID)).thenReturn(Optional.of(customer));
    }

    @Test
    void shouldRejectWithdrawalWhenFundsAreInsufficient() {
        Account account = accountWithBalance("478758", new BigDecimal("100"));
        when(accountRepository.findByAccountNumberForUpdate("478758")).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> transactionService.register(
                new TransactionCommand("478758", new BigDecimal("-575"), LocalDateTime.of(2022, 2, 1, 9, 0, 0))))
                .isInstanceOf(InsufficientFundsException.class)
                .extracting(ex -> ((InsufficientFundsException) ex).getCode())
                .isEqualTo("INSUFFICIENT_FUNDS");

        assertThat(account.getBalance()).isEqualByComparingTo("100");
        verify(accountRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
        verify(businessMetrics).incrementTransactionRejection("insufficient_funds");
    }

    @Test
    void shouldRegisterDepositAndUpdateBalance() {
        Account account = accountWithBalance("225487", new BigDecimal("100"));
        when(accountRepository.findByAccountNumberForUpdate("225487")).thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        var view = transactionService.register(
                new TransactionCommand("225487", new BigDecimal("600"), LocalDateTime.of(2022, 2, 10, 14, 30, 0)));

        assertThat(view.amount()).isEqualByComparingTo("600");
        assertThat(view.type()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(view.balanceAfter()).isEqualByComparingTo("700");
        assertThat(account.getBalance()).isEqualByComparingTo("700");

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo(TransactionType.DEPOSIT);
        verify(businessMetrics).incrementTransaction("deposit");
    }

    private static Account accountWithBalance(String accountNumber, BigDecimal balance) {
        Account account = new Account();
        account.setId(1L);
        account.setCustomerId(CUSTOMER_ID);
        account.setAccountNumber(accountNumber);
        account.setBalance(balance);
        return account;
    }
}
