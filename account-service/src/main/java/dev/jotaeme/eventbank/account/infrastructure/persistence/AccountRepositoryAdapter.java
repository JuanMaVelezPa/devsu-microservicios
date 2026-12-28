package dev.jotaeme.eventbank.account.infrastructure.persistence;

import dev.jotaeme.eventbank.account.application.dto.PageQuery;
import dev.jotaeme.eventbank.account.application.dto.PageResult;
import dev.jotaeme.eventbank.account.application.port.AccountRepositoryPort;
import dev.jotaeme.eventbank.account.domain.model.Account;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class AccountRepositoryAdapter implements AccountRepositoryPort {

    private final AccountJpaRepository jpaRepository;

    public AccountRepositoryAdapter(AccountJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Account save(Account account) {
        return jpaRepository.save(account);
    }

    @Override
    public Optional<Account> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public PageResult<Account> findAll(PageQuery query) {
        return PageAdapter.toResult(jpaRepository.findAll(PageAdapter.toPageable(query, Sort.by("id"))));
    }

    @Override
    public boolean existsByAccountNumber(String accountNumber) {
        return jpaRepository.existsByAccountNumber(accountNumber);
    }

    @Override
    public Optional<Account> findByIdForUpdate(Long id) {
        return jpaRepository.findWithLockById(id);
    }

    @Override
    public Optional<Account> findByAccountNumberForUpdate(String accountNumber) {
        return jpaRepository.findWithLockByAccountNumber(accountNumber);
    }

    @Override
    public List<Account> findByCustomerIdOrderByIdAsc(Long customerId) {
        return jpaRepository.findByCustomerIdOrderByIdAsc(customerId);
    }
}
