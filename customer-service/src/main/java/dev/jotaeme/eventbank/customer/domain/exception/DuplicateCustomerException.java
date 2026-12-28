package dev.jotaeme.eventbank.customer.domain.exception;

public class DuplicateCustomerException extends DomainException {

    public DuplicateCustomerException() {
        super("CUSTOMER_DUPLICATE", "Identification already exists");
    }
}
