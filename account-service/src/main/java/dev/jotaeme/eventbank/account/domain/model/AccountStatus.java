package dev.jotaeme.eventbank.account.domain.model;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Account status")
public enum AccountStatus {
    @Schema(description = "The account accepts transactions")
    ACTIVE,
    @Schema(description = "The account is disabled")
    INACTIVE
}
