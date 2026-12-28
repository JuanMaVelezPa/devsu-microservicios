package dev.jotaeme.eventbank.account.application;

import dev.jotaeme.eventbank.account.application.dto.CuentaReporteView;
import dev.jotaeme.eventbank.account.application.dto.MovimientoReporteView;
import dev.jotaeme.eventbank.account.application.dto.ReporteQuery;
import dev.jotaeme.eventbank.account.application.dto.ReporteView;
import dev.jotaeme.eventbank.account.application.port.ClienteReferenciaRepositoryPort;
import dev.jotaeme.eventbank.account.application.port.CuentaRepositoryPort;
import dev.jotaeme.eventbank.account.application.port.MovimientoRepositoryPort;
import dev.jotaeme.eventbank.account.domain.exception.ClienteNotFoundException;
import dev.jotaeme.eventbank.account.domain.model.ClienteReferencia;
import dev.jotaeme.eventbank.account.domain.model.Cuenta;
import dev.jotaeme.eventbank.account.domain.model.Movimiento;
import dev.jotaeme.eventbank.account.infrastructure.observability.BusinessMetrics;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReporteApplicationService {

    private final ClienteReferenciaRepositoryPort clienteReferenciaRepository;
    private final CuentaRepositoryPort cuentaRepository;
    private final MovimientoRepositoryPort movimientoRepository;
    private final BusinessMetrics businessMetrics;

    public ReporteApplicationService(
            ClienteReferenciaRepositoryPort clienteReferenciaRepository,
            CuentaRepositoryPort cuentaRepository,
            MovimientoRepositoryPort movimientoRepository,
            BusinessMetrics businessMetrics) {
        this.clienteReferenciaRepository = clienteReferenciaRepository;
        this.cuentaRepository = cuentaRepository;
        this.movimientoRepository = movimientoRepository;
        this.businessMetrics = businessMetrics;
    }

    public ReporteView generate(ReporteQuery query) {
        validateQuery(query);

        ClienteReferencia cliente = clienteReferenciaRepository.findByNombre(query.cliente().trim())
                .orElseThrow(ClienteNotFoundException::new);

        List<CuentaReporteView> cuentas = cuentaRepository.findByClienteIdOrderByIdAsc(cliente.getId()).stream()
                .map(cuenta -> toCuentaReporteView(cuenta, query))
                .toList();

        businessMetrics.incrementReporteGenerado();
        return new ReporteView(
                cliente.getNombre(),
                query.fechaDesde(),
                query.fechaHasta(),
                cuentas
        );
    }

    private void validateQuery(ReporteQuery query) {
        if (query.fechaDesde() == null) {
            throw new IllegalArgumentException("fechaDesde: es obligatoria");
        }
        if (query.fechaHasta() == null) {
            throw new IllegalArgumentException("fechaHasta: es obligatoria");
        }
        if (query.cliente() == null || query.cliente().isBlank()) {
            throw new IllegalArgumentException("cliente: es obligatorio");
        }
        if (query.fechaDesde().isAfter(query.fechaHasta())) {
            throw new IllegalArgumentException("fechaDesde: no puede ser posterior a fechaHasta");
        }
    }

    private CuentaReporteView toCuentaReporteView(Cuenta cuenta, ReporteQuery query) {
        LocalDateTime desde = query.fechaDesde().atStartOfDay();
        LocalDateTime hasta = query.fechaHasta().atTime(LocalTime.MAX);

        List<MovimientoReporteView> movimientos = movimientoRepository
                .findByCuentaIdAndFechaBetweenOrderByFechaAscIdAsc(cuenta.getId(), desde, hasta)
                .stream()
                .map(this::toMovimientoReporteView)
                .toList();

        return new CuentaReporteView(cuenta.getNumeroCuenta(), cuenta.getSaldo(), movimientos);
    }

    private MovimientoReporteView toMovimientoReporteView(Movimiento movimiento) {
        return new MovimientoReporteView(
                movimiento.getFecha(),
                movimiento.getValor(),
                movimiento.getSaldoResultante()
        );
    }
}
