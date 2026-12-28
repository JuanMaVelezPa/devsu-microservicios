package dev.jotaeme.eventbank.account.application.dto;

import java.time.LocalDate;

public record ReporteQuery(
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        String cliente
) {
}
