package dev.jotaeme.eventbank.customer.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

@ConfigurationProperties(prefix = "eventbank")
public class EventBankProperties {

    @NestedConfigurationProperty
    private Kafka kafka = new Kafka();

    @NestedConfigurationProperty
    private Outbox outbox = new Outbox();

    public Kafka getKafka() {
        return kafka;
    }

    public void setKafka(Kafka kafka) {
        this.kafka = kafka;
    }

    public Outbox getOutbox() {
        return outbox;
    }

    public void setOutbox(Outbox outbox) {
        this.outbox = outbox;
    }

    public static class Kafka {

        private String topicCustomerEvents = "eventbank.customer.events";

        public String getTopicCustomerEvents() {
            return topicCustomerEvents;
        }

        public void setTopicCustomerEvents(String topicCustomerEvents) {
            this.topicCustomerEvents = topicCustomerEvents;
        }
    }

    public static class Outbox {

        private long publishIntervalMs = 3000;
        private int batchSize = 50;
        private boolean publisherEnabled = true;

        public long getPublishIntervalMs() {
            return publishIntervalMs;
        }

        public void setPublishIntervalMs(long publishIntervalMs) {
            this.publishIntervalMs = publishIntervalMs;
        }

        public int getBatchSize() {
            return batchSize;
        }

        public void setBatchSize(int batchSize) {
            this.batchSize = batchSize;
        }

        public boolean isPublisherEnabled() {
            return publisherEnabled;
        }

        public void setPublisherEnabled(boolean publisherEnabled) {
            this.publisherEnabled = publisherEnabled;
        }
    }
}
