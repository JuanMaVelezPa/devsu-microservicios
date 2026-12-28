package dev.jotaeme.eventbank.account.application.dto;

import dev.jotaeme.eventbank.account.domain.model.AccountStatus;
import dev.jotaeme.eventbank.account.domain.model.AccountType;

public record AccountUpdateCommand(
        AccountType accountType,
        AccountStatus status
) {
}
