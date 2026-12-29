package dev.jotaeme.eventbank.account.api.dto;

import dev.jotaeme.eventbank.account.domain.model.AccountStatus;
import dev.jotaeme.eventbank.account.domain.model.AccountType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Data to create a bank account")
public record AccountRequest(
        @Schema(description = "Customer ID, as synced through Kafka", example = "1")
        @NotNull Long customerId,
        @Schema(description = "Unique account number", example = "478758")
        @NotBlank @Size(max = 20) String accountNumber,
        @Schema(description = "Account type", example = "SAVINGS")
        @NotNull AccountType accountType,
        @Schema(description = "Initial balance, 0 or more", example = "2000")
        @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal initialBalance,
        @Schema(description = "Status; ACTIVE if omitted", example = "ACTIVE")
        AccountStatus status
) {
}
