package dev.jotaeme.eventbank.customer.application.dto;

import java.util.List;

public record CustomerPageView(
        List<CustomerView> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
