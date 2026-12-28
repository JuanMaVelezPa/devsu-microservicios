package dev.jotaeme.eventbank.account.api.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "A deposit or withdrawal to register")
public record TransactionRequest(
        @Schema(description = "Target account number", example = "478758")
        @NotBlank @Size(max = 20) String accountNumber,
        @Schema(description = "Positive = deposit, negative = withdrawal", example = "-575")
        @NotNull @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @Schema(description = "Transaction date and time (ISO-8601). Defaults to now.", example = "2022-02-01T09:15:30")
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime date
) {
}
