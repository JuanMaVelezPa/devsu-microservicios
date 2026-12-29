package dev.jotaeme.eventbank.customer.api.mapper;

import dev.jotaeme.eventbank.customer.api.dto.CustomerRequest;
import dev.jotaeme.eventbank.customer.api.dto.CustomerResponse;
import dev.jotaeme.eventbank.customer.api.dto.PageResponse;
import dev.jotaeme.eventbank.customer.application.dto.CustomerCommand;
import dev.jotaeme.eventbank.customer.application.dto.CustomerView;
import dev.jotaeme.eventbank.customer.application.dto.PageResult;

public final class CustomerApiMapper {

    private CustomerApiMapper() {
    }

    public static CustomerCommand toCommand(CustomerRequest request) {
        return new CustomerCommand(
                request.name(),
                request.identification(),
                request.address(),
                request.phone(),
                request.password(),
                request.active(),
                request.gender(),
                request.age()
        );
    }

    public static CustomerResponse toResponse(CustomerView view) {
        return new CustomerResponse(
                view.id(),
                view.name(),
                view.identification(),
                view.address(),
                view.phone(),
                view.gender(),
                view.age(),
                view.active()
        );
    }

    public static PageResponse<CustomerResponse> toPageResponse(PageResult<CustomerView> page) {
        return new PageResponse<>(
                page.content().stream().map(CustomerApiMapper::toResponse).toList(),
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages(),
                page.first(),
                page.last()
        );
    }
}
