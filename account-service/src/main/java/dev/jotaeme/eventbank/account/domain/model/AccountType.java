package dev.jotaeme.eventbank.account.domain.model;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Bank account type")
public enum AccountType {
    @Schema(description = "Savings account")
    SAVINGS,
    @Schema(description = "Checking account")
    CHECKING
}
