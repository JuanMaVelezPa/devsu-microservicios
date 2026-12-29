package dev.jotaeme.eventbank.account.application.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CustomerDeletedPayload(Long id) {
}
