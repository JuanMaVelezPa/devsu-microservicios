package dev.jotaeme.eventbank.customer.application.dto;

public record CustomerView(
        Long id,
        String name,
        String identification,
        String address,
        String phone,
        String gender,
        Integer age,
        boolean active
) {
}
