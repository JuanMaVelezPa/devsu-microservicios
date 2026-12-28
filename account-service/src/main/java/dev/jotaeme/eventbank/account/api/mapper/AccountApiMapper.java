package dev.jotaeme.eventbank.account.api.mapper;

import dev.jotaeme.eventbank.account.api.dto.AccountRequest;
import dev.jotaeme.eventbank.account.api.dto.AccountResponse;
import dev.jotaeme.eventbank.account.api.dto.AccountUpdateRequest;
import dev.jotaeme.eventbank.account.api.dto.PageResponse;
import dev.jotaeme.eventbank.account.application.dto.AccountCommand;
import dev.jotaeme.eventbank.account.application.dto.AccountUpdateCommand;
import dev.jotaeme.eventbank.account.application.dto.AccountView;
import dev.jotaeme.eventbank.account.application.dto.PageResult;

public final class AccountApiMapper {

    private AccountApiMapper() {
    }

    public static AccountCommand toCommand(AccountRequest request) {
        return new AccountCommand(
                request.customerId(),
                request.accountNumber(),
                request.accountType(),
                request.initialBalance(),
                request.status()
        );
    }

    public static AccountUpdateCommand toUpdateCommand(AccountUpdateRequest request) {
        return new AccountUpdateCommand(request.accountType(), request.status());
    }

    public static AccountResponse toResponse(AccountView view) {
        return new AccountResponse(
                view.id(),
                view.customerId(),
                view.accountNumber(),
                view.accountType(),
                view.balance(),
                view.status()
        );
    }

    public static PageResponse<AccountResponse> toPageResponse(PageResult<AccountView> page) {
        return new PageResponse<>(
                page.content().stream().map(AccountApiMapper::toResponse).toList(),
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages(),
                page.first(),
                page.last()
        );
    }
}
