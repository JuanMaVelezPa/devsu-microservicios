package dev.jotaeme.eventbank.account.application.dto;

import java.util.List;

public record TransactionPageView(
        List<TransactionView> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
