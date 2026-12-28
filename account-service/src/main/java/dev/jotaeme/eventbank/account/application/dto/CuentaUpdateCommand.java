package dev.jotaeme.eventbank.account.application.dto;

import dev.jotaeme.eventbank.account.domain.model.EstadoCuenta;
import dev.jotaeme.eventbank.account.domain.model.TipoCuenta;

public record CuentaUpdateCommand(
        TipoCuenta tipoCuenta,
        EstadoCuenta estado
) {
}
