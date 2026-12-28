package dev.jotaeme.eventbank.account.domain.exception;

public class CustomerNotFoundException extends ResourceNotFoundException {

    public CustomerNotFoundException() {
        super("CUSTOMER_NOT_FOUND", "Customer not found");
    }
}
