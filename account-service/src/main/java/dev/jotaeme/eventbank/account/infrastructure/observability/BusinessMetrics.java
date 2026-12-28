package dev.jotaeme.eventbank.account.infrastructure.observability;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class BusinessMetrics {

    private final MeterRegistry meterRegistry;

    public BusinessMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void incrementCuentaOperacion(String operacion) {
        meterRegistry.counter("eventbank.cuenta.operaciones", "operacion", operacion).increment();
    }

    public void incrementMovimiento(String tipo) {
        meterRegistry.counter("eventbank.movimiento.operaciones", "tipo", tipo).increment();
    }

    public void incrementMovimientoRechazo(String motivo) {
        meterRegistry.counter("eventbank.movimiento.rechazos", "motivo", motivo).increment();
    }

    public void incrementKafkaEventoProcesado(String eventType) {
        meterRegistry.counter("eventbank.kafka.eventos.procesados", "event_type", eventType).increment();
    }

    public void incrementKafkaEventoDuplicado() {
        meterRegistry.counter("eventbank.kafka.eventos.duplicados").increment();
    }

    public void incrementReporteGenerado() {
        meterRegistry.counter("eventbank.reporte.generados").increment();
    }
}
