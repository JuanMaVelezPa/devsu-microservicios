package dev.jotaeme.eventbank.account.infrastructure.persistence;

import dev.jotaeme.eventbank.account.application.port.CustomerReferenceRepositoryPort;
import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class CustomerReferenceRepositoryAdapter implements CustomerReferenceRepositoryPort {

    private final CustomerReferenceJpaRepository jpaRepository;

    public CustomerReferenceRepositoryAdapter(CustomerReferenceJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<CustomerReference> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<CustomerReference> findByName(String name) {
        return jpaRepository.findByName(name);
    }

    @Override
    public CustomerReference save(CustomerReference customerReference) {
        return jpaRepository.save(customerReference);
    }
}
