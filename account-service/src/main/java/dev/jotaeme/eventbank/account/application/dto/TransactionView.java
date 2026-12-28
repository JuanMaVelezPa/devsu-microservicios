package dev.jotaeme.eventbank.account.application.dto;

import dev.jotaeme.eventbank.account.domain.model.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionView(
        Long id,
        Long accountId,
        String accountNumber,
        LocalDateTime date,
        TransactionType type,
        BigDecimal amount,
        BigDecimal balanceAfter
) {
}
