package dev.jotaeme.eventbank.account.api.mapper;

import dev.jotaeme.eventbank.account.api.dto.CuentaRequest;
import dev.jotaeme.eventbank.account.api.dto.CuentaResponse;
import dev.jotaeme.eventbank.account.api.dto.CuentaUpdateRequest;
import dev.jotaeme.eventbank.account.api.dto.PageResponse;
import dev.jotaeme.eventbank.account.application.dto.CuentaCommand;
import dev.jotaeme.eventbank.account.application.dto.CuentaPageView;
import dev.jotaeme.eventbank.account.application.dto.CuentaUpdateCommand;
import dev.jotaeme.eventbank.account.application.dto.CuentaView;

public final class CuentaApiMapper {

    private CuentaApiMapper() {
    }

    public static CuentaCommand toCommand(CuentaRequest request) {
        return new CuentaCommand(
                request.clienteId(),
                request.numeroCuenta(),
                request.tipoCuenta(),
                request.saldoInicial(),
                request.estado()
        );
    }

    public static CuentaUpdateCommand toUpdateCommand(CuentaUpdateRequest request) {
        return new CuentaUpdateCommand(request.tipoCuenta(), request.estado());
    }

    public static CuentaResponse toResponse(CuentaView view) {
        return new CuentaResponse(
                view.id(),
                view.clienteId(),
                view.numeroCuenta(),
                view.tipoCuenta(),
                view.saldo(),
                view.estado()
        );
    }

    public static PageResponse<CuentaResponse> toPageResponse(CuentaPageView page) {
        return new PageResponse<>(
                page.content().stream().map(CuentaApiMapper::toResponse).toList(),
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages(),
                page.first(),
                page.last()
        );
    }
}
