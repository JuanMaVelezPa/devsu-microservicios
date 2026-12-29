package dev.jotaeme.eventbank.customer.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Data to create or update a customer")
public record CustomerRequest(
        @Schema(description = "Full name", example = "Jose Lema")
        @NotBlank @Size(max = 100) String name,
        @Schema(description = "Unique identification", example = "1234567890")
        @NotBlank @Size(max = 20) String identification,
        @Schema(description = "Home address", example = "12 Main Street")
        @NotBlank @Size(max = 255) String address,
        @Schema(description = "Contact phone", example = "098254785")
        @NotBlank @Size(max = 20) String phone,
        @Schema(description = "Plain-text password. Stored as a BCrypt hash and never returned. Required on create.", example = "1234")
        String password,
        @Schema(description = "Whether the customer is active", example = "true")
        @NotNull Boolean active,
        @Schema(description = "Gender (optional)", example = "M")
        @Size(max = 20) String gender,
        @Schema(description = "Age in years (optional, 0-150)", example = "35")
        @Min(0) @Max(150) Integer age
) {
}
