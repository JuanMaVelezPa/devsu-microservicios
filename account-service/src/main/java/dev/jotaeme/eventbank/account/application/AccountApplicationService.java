package dev.jotaeme.eventbank.account.application;

import dev.jotaeme.eventbank.account.application.dto.AccountCommand;
import dev.jotaeme.eventbank.account.application.dto.AccountPageView;
import dev.jotaeme.eventbank.account.application.dto.AccountUpdateCommand;
import dev.jotaeme.eventbank.account.application.dto.AccountView;
import dev.jotaeme.eventbank.account.application.port.AccountRepositoryPort;
import dev.jotaeme.eventbank.account.application.port.CustomerReferenceRepositoryPort;
import dev.jotaeme.eventbank.account.domain.exception.AccountNotFoundException;
import dev.jotaeme.eventbank.account.domain.exception.CustomerReferenceNotFoundException;
import dev.jotaeme.eventbank.account.domain.exception.DuplicateAccountException;
import dev.jotaeme.eventbank.account.domain.exception.InactiveCustomerException;
import dev.jotaeme.eventbank.account.domain.model.Account;
import dev.jotaeme.eventbank.account.domain.model.AccountStatus;
import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import dev.jotaeme.eventbank.account.infrastructure.observability.BusinessMetrics;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AccountApplicationService {

    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private final AccountRepositoryPort accountRepository;
    private final CustomerReferenceRepositoryPort customerReferenceRepository;
    private final BusinessMetrics businessMetrics;

    public AccountApplicationService(
            AccountRepositoryPort accountRepository,
            CustomerReferenceRepositoryPort customerReferenceRepository,
            BusinessMetrics businessMetrics) {
        this.accountRepository = accountRepository;
        this.customerReferenceRepository = customerReferenceRepository;
        this.businessMetrics = businessMetrics;
    }

    public AccountView create(AccountCommand command) {
        requireActiveCustomerReference(command.customerId());
        if (accountRepository.existsByAccountNumber(command.accountNumber())) {
            throw new DuplicateAccountException();
        }

        Account account = new Account();
        account.setCustomerId(command.customerId());
        account.setAccountNumber(command.accountNumber());
        account.setAccountType(command.accountType());
        account.setBalance(command.initialBalance());
        account.setStatus(command.status() != null ? command.status() : AccountStatus.ACTIVE);
        Account saved = accountRepository.save(account);
        businessMetrics.incrementAccountOperation("create");
        return toView(saved);
    }

    @Transactional(readOnly = true)
    public AccountPageView list(int page, int size) {
        PageRequest pageable = PageRequest.of(page, normalizeSize(size), Sort.by("id").ascending());
        Page<Account> result = accountRepository.findAll(pageable);
        return new AccountPageView(
                result.getContent().stream().map(this::toView).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast()
        );
    }

    @Transactional(readOnly = true)
    public AccountView getById(Long id) {
        return toView(findAccountOrThrow(id));
    }

    public AccountView update(Long id, AccountUpdateCommand command) {
        Account account = findAccountOrThrow(id);
        account.setAccountType(command.accountType());
        account.setStatus(command.status());
        Account saved = accountRepository.save(account);
        businessMetrics.incrementAccountOperation("update");
        return toView(saved);
    }

    public void validatePagination(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("page: must be >= 0");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("size: must be between 1 and " + MAX_SIZE);
        }
    }

    private void requireActiveCustomerReference(Long customerId) {
        CustomerReference reference = customerReferenceRepository.findById(customerId)
                .orElseThrow(CustomerReferenceNotFoundException::new);
        if (!reference.isActive()) {
            throw new InactiveCustomerException();
        }
    }

    private Account findAccountOrThrow(Long id) {
        return accountRepository.findById(id).orElseThrow(AccountNotFoundException::new);
    }

    private int normalizeSize(int size) {
        if (size < 1) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }

    private AccountView toView(Account account) {
        return new AccountView(
                account.getId(),
                account.getCustomerId(),
                account.getAccountNumber(),
                account.getAccountType(),
                account.getBalance(),
                account.getStatus()
        );
    }
}
