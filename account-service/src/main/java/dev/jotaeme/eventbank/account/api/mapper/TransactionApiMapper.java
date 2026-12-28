package dev.jotaeme.eventbank.account.api.mapper;

import dev.jotaeme.eventbank.account.api.dto.PageResponse;
import dev.jotaeme.eventbank.account.api.dto.TransactionRequest;
import dev.jotaeme.eventbank.account.api.dto.TransactionResponse;
import dev.jotaeme.eventbank.account.application.dto.TransactionCommand;
import dev.jotaeme.eventbank.account.application.dto.TransactionPageView;
import dev.jotaeme.eventbank.account.application.dto.TransactionView;

public final class TransactionApiMapper {

    private TransactionApiMapper() {
    }

    public static TransactionCommand toCommand(TransactionRequest request) {
        return new TransactionCommand(request.accountNumber(), request.amount(), request.date());
    }

    public static TransactionResponse toResponse(TransactionView view) {
        return new TransactionResponse(
                view.id(),
                view.accountId(),
                view.accountNumber(),
                view.date(),
                view.type(),
                view.amount(),
                view.balanceAfter()
        );
    }

    public static PageResponse<TransactionResponse> toPageResponse(TransactionPageView page) {
        return new PageResponse<>(
                page.content().stream().map(TransactionApiMapper::toResponse).toList(),
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages(),
                page.first(),
                page.last()
        );
    }
}
