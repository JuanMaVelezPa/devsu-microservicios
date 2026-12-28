package dev.jotaeme.eventbank.customer.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    private static final String SERVICE_DESCRIPTION =
            "Customers service (port 8081).\n\n"
            + "- Customer CRUD, with passwords hashed with BCrypt.\n"
            + "- Domain events published to Kafka through a transactional outbox.\n"
            + "- Every response uses the ApiResponse envelope, with a correlationId.\n"
            + "- Optional X-Correlation-Id header for end-to-end tracing.";

    @Bean
    public OpenAPI customerServiceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Event Bank Customer Service API")
                        .description(SERVICE_DESCRIPTION)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Juan Manuel Vélez Parra")
                                .url("https://jotaeme.dev")))
                .servers(List.of(
                        new Server().url("http://localhost:8081").description("Local host, or the port published by Docker"),
                        new Server().url("http://customer-service:8081").description("Docker Compose internal network")))
                .components(new Components()
                        .addParameters("CorrelationId", buildCorrelationIdParameter()));
    }

    @Bean
    public OpenApiCustomizer correlationIdHeaderCustomizer() {
        var correlationHeader = buildCorrelationIdParameter();
        return openApi -> openApi.getPaths().values().stream()
                .flatMap(pathItem -> pathItem.readOperations().stream())
                .forEach(operation -> operation.addParametersItem(correlationHeader));
    }

    private static io.swagger.v3.oas.models.parameters.Parameter buildCorrelationIdParameter() {
        return new io.swagger.v3.oas.models.parameters.Parameter()
                .in("header")
                .name("X-Correlation-Id")
                .description("Tracing identifier. If it is missing, the service generates one and returns it in the response.")
                .required(false)
                .schema(new StringSchema().example("550e8400-e29b-41d4-a716-446655440000"));
    }
}
