package dev.jotaeme.eventbank.customer.api.controller;

import dev.jotaeme.eventbank.customer.api.context.CorrelationContext;
import dev.jotaeme.eventbank.customer.api.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
@Tag(name = "Health", description = "Basic service check")
public class HealthController {

    private final String serviceName;

    public HealthController(@Value("${spring.application.name}") String serviceName) {
        this.serviceName = serviceName;
    }

    @GetMapping
    @Operation(summary = "Health check", description = "Shows that the application responds. Use /actuator/health for Kubernetes or Docker probes.")
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Service is up"))
    public ApiResponse<HealthData> health() {
        return ApiResponse.success(new HealthData("UP", serviceName), CorrelationContext.get());
    }

    @Schema(description = "Service status")
    public record HealthData(
            @Schema(example = "UP") String status,
            @Schema(example = "customer-service") String service
    ) {
    }
}
