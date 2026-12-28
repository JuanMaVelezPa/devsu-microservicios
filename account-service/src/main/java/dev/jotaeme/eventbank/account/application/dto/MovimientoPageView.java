package dev.jotaeme.eventbank.account.application.dto;

import java.util.List;

public record MovimientoPageView(
        List<MovimientoView> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
