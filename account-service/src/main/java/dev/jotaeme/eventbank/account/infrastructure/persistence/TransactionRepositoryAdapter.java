package dev.jotaeme.eventbank.account.infrastructure.persistence;

import dev.jotaeme.eventbank.account.application.dto.PageQuery;
import dev.jotaeme.eventbank.account.application.dto.PageResult;
import dev.jotaeme.eventbank.account.application.port.TransactionRepositoryPort;
import dev.jotaeme.eventbank.account.domain.model.Transaction;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class TransactionRepositoryAdapter implements TransactionRepositoryPort {

    private final TransactionJpaRepository jpaRepository;

    public TransactionRepositoryAdapter(TransactionJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Transaction save(Transaction transaction) {
        return jpaRepository.save(transaction);
    }

    @Override
    public Optional<Transaction> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public PageResult<Transaction> findAll(PageQuery query) {
        return PageAdapter.toResult(jpaRepository.findAll(PageAdapter.toPageable(query, Sort.by("date", "id"))));
    }

    @Override
    public List<Transaction> findByAccountIdAndDateBetweenOrderByDateAscIdAsc(
            Long accountId, LocalDateTime from, LocalDateTime to) {
        return jpaRepository.findByAccountIdAndDateBetweenOrderByDateAscIdAsc(accountId, from, to);
    }
}
