package dev.jotaeme.eventbank.account.domain.exception;

public class CustomerReferenceNotFoundException extends DomainException {

    public CustomerReferenceNotFoundException() {
        super("CUSTOMER_NOT_FOUND", "Customer not found");
    }
}
