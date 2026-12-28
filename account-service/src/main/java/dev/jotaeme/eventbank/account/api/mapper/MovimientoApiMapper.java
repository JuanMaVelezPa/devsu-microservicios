package dev.jotaeme.eventbank.account.api.mapper;

import dev.jotaeme.eventbank.account.api.dto.MovimientoRequest;
import dev.jotaeme.eventbank.account.api.dto.MovimientoResponse;
import dev.jotaeme.eventbank.account.api.dto.PageResponse;
import dev.jotaeme.eventbank.account.application.dto.MovimientoCommand;
import dev.jotaeme.eventbank.account.application.dto.MovimientoPageView;
import dev.jotaeme.eventbank.account.application.dto.MovimientoView;

public final class MovimientoApiMapper {

    private MovimientoApiMapper() {
    }

    public static MovimientoCommand toCommand(MovimientoRequest request) {
        return new MovimientoCommand(request.numeroCuenta(), request.valor(), request.fecha());
    }

    public static MovimientoResponse toResponse(MovimientoView view) {
        return new MovimientoResponse(
                view.id(),
                view.cuentaId(),
                view.numeroCuenta(),
                view.fecha(),
                view.tipoMovimiento(),
                view.valor(),
                view.saldoResultante()
        );
    }

    public static PageResponse<MovimientoResponse> toPageResponse(MovimientoPageView page) {
        return new PageResponse<>(
                page.content().stream().map(MovimientoApiMapper::toResponse).toList(),
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages(),
                page.first(),
                page.last()
        );
    }
}
