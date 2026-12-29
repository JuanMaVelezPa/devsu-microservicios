package dev.jotaeme.eventbank.account.api.dto;

import dev.jotaeme.eventbank.account.domain.model.AccountStatus;
import dev.jotaeme.eventbank.account.domain.model.AccountType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Data to update the type and status of an account")
public record AccountUpdateRequest(
        @Schema(example = "CHECKING")
        @NotNull AccountType accountType,
        @Schema(example = "ACTIVE")
        @NotNull AccountStatus status
) {
}
