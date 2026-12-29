package dev.jotaeme.eventbank.account.domain.exception;

public class InactiveAccountException extends DomainException {

    public InactiveAccountException() {
        super("ACCOUNT_INACTIVE", "Account is inactive");
    }
}
