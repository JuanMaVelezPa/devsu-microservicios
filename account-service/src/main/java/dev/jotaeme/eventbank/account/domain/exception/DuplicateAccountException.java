package dev.jotaeme.eventbank.account.domain.exception;

public class DuplicateAccountException extends DomainException {

    public DuplicateAccountException() {
        super("ACCOUNT_DUPLICATE", "Account number already exists");
    }
}
