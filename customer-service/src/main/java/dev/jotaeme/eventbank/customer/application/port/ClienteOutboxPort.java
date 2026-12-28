package dev.jotaeme.eventbank.customer.application.port;

import dev.jotaeme.eventbank.customer.domain.model.Cliente;

public interface ClienteOutboxPort {

    void enqueueCreated(Cliente cliente);

    void enqueueUpdated(Cliente cliente);

    void enqueueDeleted(Long clienteId);
}
