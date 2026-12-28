package dev.jotaeme.eventbank.account.application.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionReportView(
        LocalDateTime date,
        BigDecimal amount,
        BigDecimal balanceAfter
) {
}
