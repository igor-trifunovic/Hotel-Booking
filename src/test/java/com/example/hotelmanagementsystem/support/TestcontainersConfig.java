package com.example.hotelmanagementsystem.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

    // Declared as a Spring bean rather than a JUnit @Container on purpose: Spring
    // starts it with the application context and caches that context across test
    // classes, so the whole suite pays for one PostgreSQL startup instead of one per
    // class. @ServiceConnection then overrides spring.datasource.* with the
    // container's own url, username and password.
    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgresContainer() {
        return new PostgreSQLContainer<>(DockerImageName.parse("postgres:14"));
    }
}
