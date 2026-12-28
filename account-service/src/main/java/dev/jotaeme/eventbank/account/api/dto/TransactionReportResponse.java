package dev.jotaeme.eventbank.account.api.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Schema(description = "Transaction line in a report, in chronological order")
public record TransactionReportResponse(
        @Schema(example = "2022-02-10T14:30:00")
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime date,
        @Schema(description = "Positive = deposit, negative = withdrawal", example = "600")
        BigDecimal amount,
        @Schema(description = "Balance after the transaction", example = "700")
        BigDecimal balanceAfter
) {
}
