package dev.jotaeme.eventbank.account.infrastructure.observability;

import dev.jotaeme.eventbank.account.application.port.BusinessMetricsPort;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class BusinessMetrics implements BusinessMetricsPort {

    private final MeterRegistry meterRegistry;

    public BusinessMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @Override
    public void incrementAccountOperation(String operation) {
        meterRegistry.counter("eventbank.account.operations", "operation", operation).increment();
    }

    @Override
    public void incrementTransaction(String type) {
        meterRegistry.counter("eventbank.transaction.operations", "type", type).increment();
    }

    @Override
    public void incrementTransactionRejection(String reason) {
        meterRegistry.counter("eventbank.transaction.rejections", "reason", reason).increment();
    }

    @Override
    public void incrementKafkaEventProcessed(String eventType) {
        meterRegistry.counter("eventbank.kafka.events.processed", "event_type", eventType).increment();
    }

    @Override
    public void incrementKafkaEventDuplicated() {
        meterRegistry.counter("eventbank.kafka.events.duplicated").increment();
    }

    @Override
    public void incrementReportGenerated() {
        meterRegistry.counter("eventbank.reports.generated").increment();
    }
}
