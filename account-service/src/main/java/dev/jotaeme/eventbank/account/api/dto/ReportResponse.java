package dev.jotaeme.eventbank.account.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

@Schema(description = "Account statement of a customer for a date range")
public record ReportResponse(
        @Schema(description = "Customer ID", example = "2")
        Long customerId,
        @Schema(description = "Customer name", example = "Marianela Montalvo")
        String customerName,
        @Schema(example = "2022-02-01")
        LocalDate from,
        @Schema(example = "2022-02-28")
        LocalDate to,
        @Schema(description = "The customer's accounts, with current balance and transactions in the range")
        List<AccountReportResponse> accounts
) {
}
