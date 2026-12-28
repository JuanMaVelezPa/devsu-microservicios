package dev.jotaeme.eventbank.account.application.dto;

import java.time.LocalDate;

public record ReportQuery(
        LocalDate from,
        LocalDate to,
        String customerName
) {
}
