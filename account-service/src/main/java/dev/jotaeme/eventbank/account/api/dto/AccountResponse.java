package dev.jotaeme.eventbank.account.api.dto;

import dev.jotaeme.eventbank.account.domain.model.AccountStatus;
import dev.jotaeme.eventbank.account.domain.model.AccountType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Bank account")
public record AccountResponse(
        @Schema(example = "1")
        Long id,
        @Schema(description = "Customer ID, as synced through Kafka", example = "1")
        Long customerId,
        @Schema(example = "478758")
        String accountNumber,
        @Schema(example = "SAVINGS")
        AccountType accountType,
        @Schema(description = "Current account balance", example = "1425")
        BigDecimal balance,
        @Schema(example = "ACTIVE")
        AccountStatus status
) {
}
