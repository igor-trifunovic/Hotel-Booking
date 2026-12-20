package com.example.hotelmanagementsystem;

import com.example.hotelmanagementsystem.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

// Proves the whole context wires up against a real PostgreSQL database: every bean resolves,
// and Flyway applies all migrations without a checksum or syntax error.
class HotelManagementSystemApplicationTests extends AbstractIntegrationTest {

    @Test
    void contextLoads() {
    }

}
