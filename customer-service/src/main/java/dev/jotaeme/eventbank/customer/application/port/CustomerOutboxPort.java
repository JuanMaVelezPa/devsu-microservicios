package dev.jotaeme.eventbank.customer.application.port;

import dev.jotaeme.eventbank.customer.domain.model.Customer;

public interface CustomerOutboxPort {

    void enqueueCreated(Customer customer);

    void enqueueUpdated(Customer customer);

    void enqueueDeleted(Long customerId);
}
