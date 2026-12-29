package dev.jotaeme.eventbank.customer.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CustomerTest {

    @Test
    void shouldBeActiveByDefault() {
        Customer customer = new Customer();

        assertThat(customer.isActive()).isTrue();
    }

    @Test
    void shouldStorePersonAndCustomerFields() {
        Customer customer = new Customer();
        customer.setName("Jose Lema");
        customer.setIdentification("1234567890");
        customer.setAddress("12 Main Street");
        customer.setPhone("098254785");
        customer.setPassword("hash-bcrypt");
        customer.setActive(false);

        assertThat(customer.getName()).isEqualTo("Jose Lema");
        assertThat(customer.getIdentification()).isEqualTo("1234567890");
        assertThat(customer.getAddress()).isEqualTo("12 Main Street");
        assertThat(customer.getPhone()).isEqualTo("098254785");
        assertThat(customer.getPassword()).isEqualTo("hash-bcrypt");
        assertThat(customer.isActive()).isFalse();
    }
}
