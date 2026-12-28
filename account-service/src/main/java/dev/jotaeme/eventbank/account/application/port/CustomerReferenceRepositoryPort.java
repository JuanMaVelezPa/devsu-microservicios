package dev.jotaeme.eventbank.account.application.port;

import dev.jotaeme.eventbank.account.domain.model.CustomerReference;

import java.util.Optional;

public interface CustomerReferenceRepositoryPort {

    Optional<CustomerReference> findById(Long id);

    Optional<CustomerReference> findByName(String name);

    CustomerReference save(CustomerReference customerReference);
}
