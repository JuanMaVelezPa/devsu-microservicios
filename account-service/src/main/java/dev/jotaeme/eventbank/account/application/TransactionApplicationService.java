package dev.jotaeme.eventbank.account.application;

import dev.jotaeme.eventbank.account.application.dto.PageQuery;
import dev.jotaeme.eventbank.account.application.dto.PageResult;
import dev.jotaeme.eventbank.account.application.dto.TransactionCommand;
import dev.jotaeme.eventbank.account.application.dto.TransactionView;
import dev.jotaeme.eventbank.account.application.port.AccountRepositoryPort;
import dev.jotaeme.eventbank.account.application.port.BusinessMetricsPort;
import dev.jotaeme.eventbank.account.application.port.CustomerReferenceRepositoryPort;
import dev.jotaeme.eventbank.account.application.port.TransactionRepositoryPort;
import dev.jotaeme.eventbank.account.domain.exception.AccountNotFoundException;
import dev.jotaeme.eventbank.account.domain.exception.InactiveAccountException;
import dev.jotaeme.eventbank.account.domain.exception.InactiveCustomerException;
import dev.jotaeme.eventbank.account.domain.exception.InsufficientFundsException;
import dev.jotaeme.eventbank.account.domain.exception.TransactionNotFoundException;
import dev.jotaeme.eventbank.account.domain.model.Account;
import dev.jotaeme.eventbank.account.domain.model.AccountStatus;
import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import dev.jotaeme.eventbank.account.domain.model.Transaction;
import dev.jotaeme.eventbank.account.domain.model.TransactionType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class TransactionApplicationService {

    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;
    // Largest value of the balance column, DECIMAL(12, 2)
    private static final BigDecimal MAX_BALANCE = new BigDecimal("9999999999.99");

    private final TransactionRepositoryPort transactionRepository;
    private final AccountRepositoryPort accountRepository;
    private final CustomerReferenceRepositoryPort customerReferenceRepository;
    private final BusinessMetricsPort businessMetrics;

    public TransactionApplicationService(
            TransactionRepositoryPort transactionRepository,
            AccountRepositoryPort accountRepository,
            CustomerReferenceRepositoryPort customerReferenceRepository,
            BusinessMetricsPort businessMetrics) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.customerReferenceRepository = customerReferenceRepository;
        this.businessMetrics = businessMetrics;
    }

    public TransactionView register(TransactionCommand command) {
        requireNonZeroAmount(command.amount());

        Account account = accountRepository.findByAccountNumberForUpdate(command.accountNumber())
                .orElseThrow(AccountNotFoundException::new);
        requireActiveAccountAndCustomer(account);

        LocalDateTime date = command.date() != null ? command.date() : LocalDateTime.now();
        BigDecimal balanceAfter = account.getBalance().add(command.amount());
        TransactionType type = resolveTransactionType(command.amount());

        if (type == TransactionType.WITHDRAWAL && balanceAfter.compareTo(BigDecimal.ZERO) < 0) {
            businessMetrics.incrementTransactionRejection("insufficient_funds");
            throw new InsufficientFundsException();
        }
        if (balanceAfter.compareTo(MAX_BALANCE) > 0) {
            throw new IllegalArgumentException("amount: the balance would exceed " + MAX_BALANCE);
        }

        account.setBalance(balanceAfter);
        accountRepository.save(account);

        Transaction transaction = new Transaction();
        transaction.setAccountId(account.getId());
        transaction.setDate(date);
        transaction.setType(type);
        transaction.setAmount(command.amount());
        transaction.setBalanceAfter(balanceAfter);

        businessMetrics.incrementTransaction(type.name().toLowerCase());
        return toView(transactionRepository.save(transaction), account.getAccountNumber());
    }

    @Transactional(readOnly = true)
    public PageResult<TransactionView> list(int page, int size) {
        PageResult<Transaction> result = transactionRepository.findAll(new PageQuery(page, normalizeSize(size)));
        Map<Long, String> accountNumbers = resolveAccountNumbers(result.content());
        return result.map(transaction -> toView(transaction, accountNumbers.get(transaction.getAccountId())));
    }

    @Transactional(readOnly = true)
    public TransactionView getById(Long id) {
        Transaction transaction = findTransactionOrThrow(id);
        String accountNumber = accountRepository.findById(transaction.getAccountId())
                .map(Account::getAccountNumber)
                .orElseThrow(AccountNotFoundException::new);
        return toView(transaction, accountNumber);
    }

    public void validatePagination(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("page: must be >= 0");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("size: must be between 1 and " + MAX_SIZE);
        }
    }

    private void requireActiveAccountAndCustomer(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            businessMetrics.incrementTransactionRejection("account_inactive");
            throw new InactiveAccountException();
        }
        boolean customerActive = customerReferenceRepository.findById(account.getCustomerId())
                .filter(CustomerReference::isActive)
                .isPresent();
        if (!customerActive) {
            businessMetrics.incrementTransactionRejection("customer_inactive");
            throw new InactiveCustomerException();
        }
    }

    private void requireNonZeroAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalArgumentException("amount: must not be 0");
        }
    }

    private TransactionType resolveTransactionType(BigDecimal amount) {
        return amount.compareTo(BigDecimal.ZERO) > 0 ? TransactionType.DEPOSIT : TransactionType.WITHDRAWAL;
    }

    private Transaction findTransactionOrThrow(Long id) {
        return transactionRepository.findById(id).orElseThrow(TransactionNotFoundException::new);
    }

    private Map<Long, String> resolveAccountNumbers(List<Transaction> transactions) {
        Set<Long> accountIds = transactions.stream()
                .map(Transaction::getAccountId)
                .collect(Collectors.toSet());

        return accountIds.stream()
                .map(accountRepository::findById)
                .flatMap(Optional::stream)
                .collect(Collectors.toMap(Account::getId, Account::getAccountNumber));
    }

    private int normalizeSize(int size) {
        if (size < 1) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }

    private TransactionView toView(Transaction transaction, String accountNumber) {
        return new TransactionView(
                transaction.getId(),
                transaction.getAccountId(),
                accountNumber,
                transaction.getDate(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getBalanceAfter()
        );
    }
}
