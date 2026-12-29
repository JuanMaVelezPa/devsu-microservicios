package dev.jotaeme.eventbank.customer;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * One PostgreSQL container for all the test contexts of this module.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

    // Same image as docker-compose.yml
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:19.0-alpine");

    // Closing a context must not stop the container: other contexts share it
    @Bean(destroyMethod = "")
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return POSTGRES;
    }
}
