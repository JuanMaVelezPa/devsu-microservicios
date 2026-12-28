package dev.jotaeme.eventbank.account.application.dto;

import dev.jotaeme.eventbank.account.domain.model.EstadoCuenta;
import dev.jotaeme.eventbank.account.domain.model.TipoCuenta;

import java.math.BigDecimal;

public record CuentaCommand(
        Long clienteId,
        String numeroCuenta,
        TipoCuenta tipoCuenta,
        BigDecimal saldoInicial,
        EstadoCuenta estado
) {
}
