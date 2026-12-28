package dev.jotaeme.eventbank.account.api.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import dev.jotaeme.eventbank.account.domain.model.TransactionType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "A registered transaction, with the balance after it")
public record TransactionResponse(
        @Schema(example = "1")
        Long id,
        @Schema(example = "1")
        Long accountId,
        @Schema(example = "478758")
        String accountNumber,
        @Schema(example = "2022-02-01T09:15:30")
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime date,
        @Schema(description = "DEPOSIT or WITHDRAWAL, from the sign of the amount", example = "WITHDRAWAL")
        TransactionType type,
        @Schema(example = "-575")
        BigDecimal amount,
        @Schema(description = "Account balance after the transaction", example = "1425")
        BigDecimal balanceAfter
) {
}
