package dev.jotaeme.eventbank.account.domain.exception;

public class InactiveCustomerException extends DomainException {

    public InactiveCustomerException() {
        super("CUSTOMER_INACTIVE", "Customer is inactive");
    }
}
