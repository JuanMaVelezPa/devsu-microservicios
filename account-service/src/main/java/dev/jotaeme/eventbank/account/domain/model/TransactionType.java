package dev.jotaeme.eventbank.account.domain.model;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Transaction type, from the sign of the amount")
public enum TransactionType {
    @Schema(description = "Positive amount")
    DEPOSIT,
    @Schema(description = "Negative amount")
    WITHDRAWAL
}
