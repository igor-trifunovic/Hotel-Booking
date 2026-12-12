package com.example.hotelbookingapp;

import com.example.hotelbookingapp.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

// Proves the whole context wires up against a real PostgreSQL database: every bean resolves,
// and Flyway applies all five migrations without a checksum or syntax error.
class HotelBookingAppApplicationTests extends AbstractIntegrationTest {

    @Test
    void contextLoads() {
    }

}
