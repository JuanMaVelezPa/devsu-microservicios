package dev.jotaeme.eventbank.account.application.port;

public interface BusinessMetricsPort {

    void incrementAccountOperation(String operation);

    void incrementTransaction(String type);

    void incrementTransactionRejection(String reason);

    void incrementKafkaEventProcessed(String eventType);

    void incrementKafkaEventDuplicated();

    void incrementReportGenerated();
}
