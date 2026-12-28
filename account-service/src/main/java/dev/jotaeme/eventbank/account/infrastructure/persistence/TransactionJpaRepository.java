package dev.jotaeme.eventbank.account.infrastructure.persistence;

import dev.jotaeme.eventbank.account.domain.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface TransactionJpaRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAccountIdAndDateBetweenOrderByDateAscIdAsc(
            Long accountId, LocalDateTime from, LocalDateTime to);
}
