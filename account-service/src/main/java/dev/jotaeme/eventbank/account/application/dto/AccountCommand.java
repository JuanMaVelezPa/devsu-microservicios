package dev.jotaeme.eventbank.account.application.dto;

import dev.jotaeme.eventbank.account.domain.model.AccountStatus;
import dev.jotaeme.eventbank.account.domain.model.AccountType;

import java.math.BigDecimal;

public record AccountCommand(
        Long customerId,
        String accountNumber,
        AccountType accountType,
        BigDecimal initialBalance,
        AccountStatus status
) {
}
