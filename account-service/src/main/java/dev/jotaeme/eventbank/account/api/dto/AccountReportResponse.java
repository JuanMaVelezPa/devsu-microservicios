package dev.jotaeme.eventbank.account.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Account summary in a report")
public record AccountReportResponse(
        @Schema(example = "225487")
        String accountNumber,
        @Schema(description = "Balance when the report is generated", example = "700")
        BigDecimal currentBalance,
        @Schema(description = "Transactions in the range; empty if there were none")
        List<TransactionReportResponse> transactions
) {
}
