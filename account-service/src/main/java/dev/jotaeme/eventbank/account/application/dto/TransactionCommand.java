package dev.jotaeme.eventbank.account.application.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionCommand(
        String accountNumber,
        BigDecimal amount,
        LocalDateTime date
) {
}
