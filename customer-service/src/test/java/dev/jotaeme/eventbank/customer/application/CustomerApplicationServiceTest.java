package dev.jotaeme.eventbank.customer.application;

import dev.jotaeme.eventbank.customer.application.dto.CustomerCommand;
import dev.jotaeme.eventbank.customer.application.port.CustomerOutboxPort;
import dev.jotaeme.eventbank.customer.application.port.CustomerRepositoryPort;
import dev.jotaeme.eventbank.customer.domain.exception.DuplicateCustomerException;
import dev.jotaeme.eventbank.customer.domain.model.Customer;
import dev.jotaeme.eventbank.customer.infrastructure.observability.BusinessMetrics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerApplicationServiceTest {

    @Mock
    private CustomerRepositoryPort customerRepository;

    @Mock
    private CustomerOutboxPort customerOutboxPort;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private BusinessMetrics businessMetrics;

    @InjectMocks
    private CustomerApplicationService customerService;

    @Test
    void shouldCreateCustomerAndEnqueueOutboxEvent() {
        CustomerCommand command = sampleCommand("1234567890");
        when(customerRepository.existsByIdentification("1234567890")).thenReturn(false);
        when(passwordEncoder.encode("1234")).thenReturn("encoded-secret");
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> {
            Customer saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        var view = customerService.create(command);

        assertThat(view.id()).isEqualTo(1L);
        assertThat(view.name()).isEqualTo("Jose Lema");
        assertThat(view.active()).isTrue();
        verify(customerOutboxPort).enqueueCreated(any(Customer.class));
        verify(businessMetrics).incrementCustomerOperation("create");
    }

    @Test
    void shouldThrowWhenIdentificationIsDuplicated() {
        when(customerRepository.existsByIdentification("1234567890")).thenReturn(true);

        assertThatThrownBy(() -> customerService.create(sampleCommand("1234567890")))
                .isInstanceOf(DuplicateCustomerException.class);

        verify(customerRepository, never()).save(any());
        verify(customerOutboxPort, never()).enqueueCreated(any());
    }

    @Test
    void shouldSoftDelete() {
        Customer existing = new Customer();
        existing.setId(7L);
        existing.setName("Jose Lema");
        existing.setIdentification("1234567890");
        existing.setActive(true);
        when(customerRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(customerRepository.save(existing)).thenReturn(existing);

        var view = customerService.deleteLogical(7L);

        assertThat(view.active()).isFalse();
        verify(customerOutboxPort).enqueueDeleted(7L);
        verify(businessMetrics).incrementCustomerOperation("delete");
    }

    @Test
    void shouldRequirePasswordOnCreate() {
        CustomerCommand command = new CustomerCommand(
                "Jose Lema", "1234567890", "12 Main Street", "099", " ", true, null, null);

        assertThatThrownBy(() -> customerService.create(command))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("password");
    }

    private static CustomerCommand sampleCommand(String identification) {
        return new CustomerCommand(
                "Jose Lema",
                identification,
                "12 Main Street",
                "098254785",
                "1234",
                true,
                null,
                null);
    }
}
