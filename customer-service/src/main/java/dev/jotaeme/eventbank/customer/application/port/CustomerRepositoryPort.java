package dev.jotaeme.eventbank.customer.application.port;

import dev.jotaeme.eventbank.customer.domain.model.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface CustomerRepositoryPort {

    Customer save(Customer customer);

    Optional<Customer> findById(Long id);

    Optional<Customer> findByIdentification(String identification);

    boolean existsByIdentification(String identification);

    Page<Customer> findAll(Pageable pageable);
}
