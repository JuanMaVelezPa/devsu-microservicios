package dev.jotaeme.eventbank.customer.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Standard API response envelope")
public record ApiResponse<T>(
        @Schema(description = "true when the operation succeeds", example = "true")
        boolean success,
        @Schema(description = "Business payload when success=true")
        T data,
        @Schema(description = "Error detail when success=false")
        ErrorInfo error,
        @Schema(description = "Tracing ID, also in the X-Correlation-Id header", example = "550e8400-e29b-41d4-a716-446655440000")
        String correlationId
) {

    @Schema(description = "Error code and message")
    public record ErrorInfo(
            @Schema(description = "Stable error code", example = "CUSTOMER_DUPLICATE")
            String code,
            @Schema(description = "Readable message", example = "Identification already exists")
            String message
    ) {
    }

    public static <T> ApiResponse<T> success(T data, String correlationId) {
        return new ApiResponse<>(true, data, null, correlationId);
    }

    public static <T> ApiResponse<T> error(String code, String message, String correlationId) {
        return new ApiResponse<>(false, null, new ErrorInfo(code, message), correlationId);
    }
}
