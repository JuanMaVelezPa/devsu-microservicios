package dev.jotaeme.eventbank.account.infrastructure.observability;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class BusinessMetrics {

    private final MeterRegistry meterRegistry;

    public BusinessMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void incrementAccountOperation(String operation) {
        meterRegistry.counter("eventbank.account.operations", "operation", operation).increment();
    }

    public void incrementTransaction(String type) {
        meterRegistry.counter("eventbank.transaction.operations", "type", type).increment();
    }

    public void incrementTransactionRejection(String reason) {
        meterRegistry.counter("eventbank.transaction.rejections", "reason", reason).increment();
    }

    public void incrementKafkaEventProcessed(String eventType) {
        meterRegistry.counter("eventbank.kafka.events.processed", "event_type", eventType).increment();
    }

    public void incrementKafkaEventDuplicated() {
        meterRegistry.counter("eventbank.kafka.events.duplicated").increment();
    }

    public void incrementReportGenerated() {
        meterRegistry.counter("eventbank.reports.generated").increment();
    }
}
