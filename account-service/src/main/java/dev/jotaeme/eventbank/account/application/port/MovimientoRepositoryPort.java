package dev.jotaeme.eventbank.account.application.port;

import dev.jotaeme.eventbank.account.domain.model.Movimiento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MovimientoRepositoryPort {

    Movimiento save(Movimiento movimiento);

    Optional<Movimiento> findById(Long id);

    Page<Movimiento> findAll(Pageable pageable);

    List<Movimiento> findByCuentaIdAndFechaBetweenOrderByFechaAscIdAsc(
            Long cuentaId, LocalDateTime fechaDesde, LocalDateTime fechaHasta);
}
