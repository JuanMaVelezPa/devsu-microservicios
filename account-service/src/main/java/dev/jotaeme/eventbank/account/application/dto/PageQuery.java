package dev.jotaeme.eventbank.account.application.dto;

/**
 * A page request. The page index is zero-based.
 */
public record PageQuery(int page, int size) {
}
