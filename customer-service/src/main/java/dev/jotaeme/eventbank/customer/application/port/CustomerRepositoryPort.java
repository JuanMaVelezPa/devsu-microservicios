package dev.jotaeme.eventbank.customer.application.port;

import dev.jotaeme.eventbank.customer.application.dto.PageQuery;
import dev.jotaeme.eventbank.customer.application.dto.PageResult;
import dev.jotaeme.eventbank.customer.domain.model.Customer;

import java.util.Optional;

public interface CustomerRepositoryPort {

    Customer save(Customer customer);

    Optional<Customer> findById(Long id);

    Optional<Customer> findByIdentification(String identification);

    boolean existsByIdentification(String identification);

    /** Sorted by ID, ascending. */
    PageResult<Customer> findAll(PageQuery query);
}
