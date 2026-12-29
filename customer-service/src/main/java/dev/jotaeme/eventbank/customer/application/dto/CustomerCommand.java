package dev.jotaeme.eventbank.customer.application.dto;

public record CustomerCommand(
        String name,
        String identification,
        String address,
        String phone,
        String password,
        Boolean active,
        String gender,
        Integer age
) {
}
