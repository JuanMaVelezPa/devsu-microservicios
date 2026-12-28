package dev.jotaeme.eventbank.customer.application.event;

public final class CustomerEventType {

    public static final String AGGREGATE_TYPE = "CUSTOMER";
    public static final String CREATED = "CustomerCreated";
    public static final String UPDATED = "CustomerUpdated";
    public static final String DELETED = "CustomerDeleted";

    private CustomerEventType() {
    }
}
