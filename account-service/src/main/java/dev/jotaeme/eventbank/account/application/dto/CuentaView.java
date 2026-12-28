package dev.jotaeme.eventbank.account.application.dto;

import dev.jotaeme.eventbank.account.domain.model.EstadoCuenta;
import dev.jotaeme.eventbank.account.domain.model.TipoCuenta;

import java.math.BigDecimal;

public record CuentaView(
        Long id,
        Long clienteId,
        String numeroCuenta,
        TipoCuenta tipoCuenta,
        BigDecimal saldo,
        EstadoCuenta estado
) {
}
