package dev.jotaeme.eventbank.account.application.dto;

import java.time.LocalDate;

public record ReportQuery(
        Long customerId,
        LocalDate from,
        LocalDate to
) {
}
