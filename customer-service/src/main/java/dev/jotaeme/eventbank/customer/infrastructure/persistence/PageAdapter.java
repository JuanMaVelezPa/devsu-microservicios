package dev.jotaeme.eventbank.customer.infrastructure.persistence;

import dev.jotaeme.eventbank.customer.application.dto.PageQuery;
import dev.jotaeme.eventbank.customer.application.dto.PageResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Converts between the application pagination types and Spring Data.
 */
final class PageAdapter {

    private PageAdapter() {
    }

    static Pageable toPageable(PageQuery query, Sort sort) {
        return PageRequest.of(query.page(), query.size(), sort);
    }

    static <T> PageResult<T> toResult(Page<T> page) {
        return new PageResult<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}
