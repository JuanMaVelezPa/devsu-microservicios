package dev.jotaeme.eventbank.customer.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "One page of results")
public record PageResponse<T>(
        @Schema(description = "Items on this page")
        List<T> content,
        @Schema(description = "Page index (zero-based)", example = "0")
        int page,
        @Schema(description = "Page size", example = "20")
        int size,
        @Schema(description = "Total number of items", example = "3")
        long totalElements,
        @Schema(description = "Total number of pages", example = "1")
        int totalPages,
        @Schema(example = "true")
        boolean first,
        @Schema(example = "true")
        boolean last
) {
}
