package dev.jotaeme.eventbank.account.application.dto;

import java.math.BigDecimal;
import java.util.List;

public record AccountReportView(
        String accountNumber,
        BigDecimal currentBalance,
        List<TransactionReportView> transactions
) {
}
