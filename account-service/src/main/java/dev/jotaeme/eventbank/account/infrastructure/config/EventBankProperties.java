package dev.jotaeme.eventbank.account.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

@ConfigurationProperties(prefix = "eventbank")
public class EventBankProperties {

    @NestedConfigurationProperty
    private Kafka kafka = new Kafka();

    public Kafka getKafka() {
        return kafka;
    }

    public void setKafka(Kafka kafka) {
        this.kafka = kafka;
    }

    public static class Kafka {

        private String topicCustomerEvents = "eventbank.customer.events";
        private String consumerGroup = "account-service-customer-events";
        private long retryInitialIntervalMs = 1000;

        public String getTopicCustomerEvents() {
            return topicCustomerEvents;
        }

        public void setTopicCustomerEvents(String topicCustomerEvents) {
            this.topicCustomerEvents = topicCustomerEvents;
        }

        public String getConsumerGroup() {
            return consumerGroup;
        }

        public void setConsumerGroup(String consumerGroup) {
            this.consumerGroup = consumerGroup;
        }

        public long getRetryInitialIntervalMs() {
            return retryInitialIntervalMs;
        }

        public void setRetryInitialIntervalMs(long retryInitialIntervalMs) {
            this.retryInitialIntervalMs = retryInitialIntervalMs;
        }
    }
}
