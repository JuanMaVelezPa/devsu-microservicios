package dev.jotaeme.eventbank.account.application.port;

import dev.jotaeme.eventbank.account.application.dto.PageQuery;
import dev.jotaeme.eventbank.account.application.dto.PageResult;
import dev.jotaeme.eventbank.account.domain.model.Transaction;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransactionRepositoryPort {

    Transaction save(Transaction transaction);

    Optional<Transaction> findById(Long id);

    /** Sorted by date and ID, ascending. */
    PageResult<Transaction> findAll(PageQuery query);

    List<Transaction> findByAccountIdAndDateBetweenOrderByDateAscIdAsc(
            Long accountId, LocalDateTime from, LocalDateTime to);
}
