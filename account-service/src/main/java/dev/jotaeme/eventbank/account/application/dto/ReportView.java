package dev.jotaeme.eventbank.account.application.dto;

import java.time.LocalDate;
import java.util.List;

public record ReportView(
        String customerName,
        LocalDate from,
        LocalDate to,
        List<AccountReportView> accounts
) {
}
