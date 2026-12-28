package dev.jotaeme.eventbank.account.infrastructure.persistence;

import dev.jotaeme.eventbank.account.domain.model.CustomerReference;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerReferenceJpaRepository extends JpaRepository<CustomerReference, Long> {
}
