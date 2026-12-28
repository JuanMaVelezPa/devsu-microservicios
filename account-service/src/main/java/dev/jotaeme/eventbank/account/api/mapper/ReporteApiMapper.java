package dev.jotaeme.eventbank.account.api.mapper;

import dev.jotaeme.eventbank.account.api.dto.CuentaReporteResponse;
import dev.jotaeme.eventbank.account.api.dto.MovimientoReporteResponse;
import dev.jotaeme.eventbank.account.api.dto.ReporteResponse;
import dev.jotaeme.eventbank.account.application.dto.CuentaReporteView;
import dev.jotaeme.eventbank.account.application.dto.MovimientoReporteView;
import dev.jotaeme.eventbank.account.application.dto.ReporteView;

public final class ReporteApiMapper {

    private ReporteApiMapper() {
    }

    public static ReporteResponse toResponse(ReporteView view) {
        return new ReporteResponse(
                view.cliente(),
                view.fechaDesde(),
                view.fechaHasta(),
                view.cuentas().stream().map(ReporteApiMapper::toCuentaResponse).toList()
        );
    }

    private static CuentaReporteResponse toCuentaResponse(CuentaReporteView view) {
        return new CuentaReporteResponse(
                view.numeroCuenta(),
                view.saldoActual(),
                view.movimientos().stream().map(ReporteApiMapper::toMovimientoResponse).toList()
        );
    }

    private static MovimientoReporteResponse toMovimientoResponse(MovimientoReporteView view) {
        return new MovimientoReporteResponse(view.fecha(), view.valor(), view.saldoResultante());
    }
}
