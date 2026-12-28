package dev.jotaeme.eventbank.account.domain.exception;

public class AccountNotFoundException extends ResourceNotFoundException {

    public AccountNotFoundException() {
        super("ACCOUNT_NOT_FOUND", "Account not found");
    }
}
