package com.example.hotelmanagementsystem.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

// Base class for every test that needs a database.
//
// Flyway applies the migrations into the fresh container before the first test runs, so
// the migrations themselves are part of what the suite verifies - a broken
// migration fails the build instead of surfacing on the next deploy.
//
// Requires a running Docker daemon.
@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
public abstract class AbstractIntegrationTest {
}
