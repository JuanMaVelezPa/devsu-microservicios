package dev.jotaeme.eventbank.account.application.event;

/**
 * The event can never be processed, so retrying it is useless.
 */
public class InvalidCustomerEventException extends RuntimeException {

    public InvalidCustomerEventException(String message) {
        super(message);
    }

    public InvalidCustomerEventException(String message, Throwable cause) {
        super(message, cause);
    }
}
