package com.payflow;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Shared Testcontainers wiring for integration tests. Requires a running Docker
 * engine (available in CI and via Docker Desktop locally). Spring Boot injects the
 * container's connection details automatically via {@code @ServiceConnection}.
 *
 * <p>Redis auto-config connects lazily, so a Redis container is not needed for the
 * context-load test; it is added in later phases where Redis behaviour is exercised.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    public PostgreSQLContainer<?> postgresContainer() {
        return new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));
    }
}
