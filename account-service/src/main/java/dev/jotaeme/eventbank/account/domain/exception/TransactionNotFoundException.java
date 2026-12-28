package dev.jotaeme.eventbank.account.domain.exception;

public class TransactionNotFoundException extends ResourceNotFoundException {

    public TransactionNotFoundException() {
        super("TRANSACTION_NOT_FOUND", "Transaction not found");
    }
}
