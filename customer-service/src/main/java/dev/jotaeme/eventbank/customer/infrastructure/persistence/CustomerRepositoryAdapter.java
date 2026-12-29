package dev.jotaeme.eventbank.customer.infrastructure.persistence;

import dev.jotaeme.eventbank.customer.application.dto.PageQuery;
import dev.jotaeme.eventbank.customer.application.dto.PageResult;
import dev.jotaeme.eventbank.customer.application.port.CustomerRepositoryPort;
import dev.jotaeme.eventbank.customer.domain.model.Customer;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class CustomerRepositoryAdapter implements CustomerRepositoryPort {

    private final CustomerJpaRepository jpaRepository;

    public CustomerRepositoryAdapter(CustomerJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Customer save(Customer customer) {
        return jpaRepository.save(customer);
    }

    @Override
    public Optional<Customer> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<Customer> findByIdentification(String identification) {
        return jpaRepository.findByIdentification(identification);
    }

    @Override
    public boolean existsByIdentification(String identification) {
        return jpaRepository.existsByIdentification(identification);
    }

    @Override
    public PageResult<Customer> findAll(PageQuery query) {
        return PageAdapter.toResult(jpaRepository.findAll(PageAdapter.toPageable(query, Sort.by("id"))));
    }
}
