package dev.jotaeme.eventbank.account.application.port;

import dev.jotaeme.eventbank.account.domain.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransactionRepositoryPort {

    Transaction save(Transaction transaction);

    Optional<Transaction> findById(Long id);

    Page<Transaction> findAll(Pageable pageable);

    List<Transaction> findByAccountIdAndDateBetweenOrderByDateAscIdAsc(
            Long accountId, LocalDateTime from, LocalDateTime to);
}
