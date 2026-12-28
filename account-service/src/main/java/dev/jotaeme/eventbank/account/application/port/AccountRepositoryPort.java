package dev.jotaeme.eventbank.account.application.port;

import dev.jotaeme.eventbank.account.application.dto.PageQuery;
import dev.jotaeme.eventbank.account.application.dto.PageResult;
import dev.jotaeme.eventbank.account.domain.model.Account;

import java.util.List;
import java.util.Optional;

public interface AccountRepositoryPort {

    Account save(Account account);

    Optional<Account> findById(Long id);

    /**
     * Locks the account until the transaction ends. Every write to an account must read it with a lock,
     * because saving it also writes its balance.
     */
    Optional<Account> findByIdForUpdate(Long id);

    /** Same lock as {@link #findByIdForUpdate}. */
    Optional<Account> findByAccountNumberForUpdate(String accountNumber);

    /** Sorted by ID, ascending. */
    PageResult<Account> findAll(PageQuery query);

    boolean existsByAccountNumber(String accountNumber);

    List<Account> findByCustomerIdOrderByIdAsc(Long customerId);
}
