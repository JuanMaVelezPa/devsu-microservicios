package dev.jotaeme.eventbank.customer.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "A stored customer, without the password")
public record CustomerResponse(
        @Schema(description = "Internal ID", example = "1")
        Long id,
        @Schema(example = "Jose Lema")
        String name,
        @Schema(example = "1234567890")
        String identification,
        @Schema(example = "12 Main Street")
        String address,
        @Schema(example = "098254785")
        String phone,
        @Schema(example = "M")
        String gender,
        @Schema(example = "35")
        Integer age,
        @Schema(description = "false after a soft delete", example = "true")
        boolean active
) {
}
