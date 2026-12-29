package dev.jotaeme.eventbank.account.application.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CustomerEventPayload(
        Long id,
        String name,
        String identification,
        Boolean active
) {
}
