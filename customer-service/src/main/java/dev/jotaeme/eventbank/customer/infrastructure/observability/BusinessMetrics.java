package dev.jotaeme.eventbank.customer.infrastructure.observability;

import dev.jotaeme.eventbank.customer.application.port.BusinessMetricsPort;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class BusinessMetrics implements BusinessMetricsPort {

    private final MeterRegistry meterRegistry;

    public BusinessMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @Override
    public void incrementCustomerOperation(String operation) {
        meterRegistry.counter("eventbank.customer.operations", "operation", operation).increment();
    }

    public void incrementOutboxPublished(String eventType) {
        meterRegistry.counter("eventbank.outbox.published", "event_type", eventType).increment();
    }
}
