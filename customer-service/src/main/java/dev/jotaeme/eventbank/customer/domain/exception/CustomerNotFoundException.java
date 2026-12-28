package dev.jotaeme.eventbank.customer.domain.exception;

public class CustomerNotFoundException extends ResourceNotFoundException {

    public CustomerNotFoundException() {
        super("CUSTOMER_NOT_FOUND", "Customer not found");
    }
}
