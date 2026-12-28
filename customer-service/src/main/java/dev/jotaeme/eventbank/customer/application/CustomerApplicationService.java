package dev.jotaeme.eventbank.customer.application;

import dev.jotaeme.eventbank.customer.application.dto.CustomerCommand;
import dev.jotaeme.eventbank.customer.application.dto.CustomerPageView;
import dev.jotaeme.eventbank.customer.application.dto.CustomerView;
import dev.jotaeme.eventbank.customer.application.port.CustomerOutboxPort;
import dev.jotaeme.eventbank.customer.application.port.CustomerRepositoryPort;
import dev.jotaeme.eventbank.customer.domain.exception.CustomerNotFoundException;
import dev.jotaeme.eventbank.customer.domain.exception.DuplicateCustomerException;
import dev.jotaeme.eventbank.customer.domain.model.Customer;
import dev.jotaeme.eventbank.customer.infrastructure.observability.BusinessMetrics;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CustomerApplicationService {

    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private final CustomerRepositoryPort customerRepository;
    private final CustomerOutboxPort customerOutboxPort;
    private final PasswordEncoder passwordEncoder;
    private final BusinessMetrics businessMetrics;

    public CustomerApplicationService(
            CustomerRepositoryPort customerRepository,
            CustomerOutboxPort customerOutboxPort,
            PasswordEncoder passwordEncoder,
            BusinessMetrics businessMetrics) {
        this.customerRepository = customerRepository;
        this.customerOutboxPort = customerOutboxPort;
        this.passwordEncoder = passwordEncoder;
        this.businessMetrics = businessMetrics;
    }

    public CustomerView create(CustomerCommand command) {
        requirePasswordOnCreate(command.password());
        if (customerRepository.existsByIdentification(command.identification())) {
            throw new DuplicateCustomerException();
        }
        Customer customer = mapToEntity(new Customer(), command);
        customer.setPassword(passwordEncoder.encode(command.password()));
        customer = customerRepository.save(customer);
        customerOutboxPort.enqueueCreated(customer);
        businessMetrics.incrementCustomerOperation("create");
        return toView(customer);
    }

    @Transactional(readOnly = true)
    public CustomerPageView list(int page, int size) {
        PageRequest pageable = PageRequest.of(page, normalizeSize(size), Sort.by("id").ascending());
        Page<Customer> result = customerRepository.findAll(pageable);
        return new CustomerPageView(
                result.getContent().stream().map(this::toView).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast()
        );
    }

    @Transactional(readOnly = true)
    public CustomerView getById(Long id) {
        return toView(findCustomerOrThrow(id));
    }

    public CustomerView update(Long id, CustomerCommand command) {
        Customer customer = findCustomerOrThrow(id);
        validateUniqueIdentification(customer, command.identification());
        applyPersonFields(customer, command);
        if (command.password() != null && !command.password().isBlank()) {
            customer.setPassword(passwordEncoder.encode(command.password()));
        }
        customer.setActive(command.active());
        customer = customerRepository.save(customer);
        customerOutboxPort.enqueueUpdated(customer);
        businessMetrics.incrementCustomerOperation("update");
        return toView(customer);
    }

    public CustomerView deleteLogical(Long id) {
        Customer customer = findCustomerOrThrow(id);
        customer.setActive(false);
        customer = customerRepository.save(customer);
        customerOutboxPort.enqueueDeleted(customer.getId());
        businessMetrics.incrementCustomerOperation("delete");
        return toView(customer);
    }

    public void validatePagination(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("page: must be >= 0");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("size: must be between 1 and " + MAX_SIZE);
        }
    }

    private Customer findCustomerOrThrow(Long id) {
        return customerRepository.findById(id).orElseThrow(CustomerNotFoundException::new);
    }

    private void validateUniqueIdentification(Customer customer, String identification) {
        customerRepository.findByIdentification(identification)
                .filter(existing -> !existing.getId().equals(customer.getId()))
                .ifPresent(existing -> {
                    throw new DuplicateCustomerException();
                });
    }

    private void requirePasswordOnCreate(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("password: is required");
        }
    }

    private int normalizeSize(int size) {
        if (size < 1) {
            return DEFAULT_SIZE;
        }
        return Math.min(size, MAX_SIZE);
    }

    private Customer mapToEntity(Customer customer, CustomerCommand command) {
        applyPersonFields(customer, command);
        customer.setActive(command.active());
        return customer;
    }

    private void applyPersonFields(Customer customer, CustomerCommand command) {
        customer.setName(command.name());
        customer.setIdentification(command.identification());
        customer.setAddress(command.address());
        customer.setPhone(command.phone());
        customer.setGender(command.gender());
        customer.setAge(command.age());
    }

    private CustomerView toView(Customer customer) {
        return new CustomerView(
                customer.getId(),
                customer.getName(),
                customer.getIdentification(),
                customer.getAddress(),
                customer.getPhone(),
                customer.getGender(),
                customer.getAge(),
                customer.isActive()
        );
    }
}
