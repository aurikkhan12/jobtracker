package com.jobtracker;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Verifies the whole Spring application context wires up: entities, repositories, services,
 * controllers, the scraper and the scheduler. Test properties (src/test/resources) use an
 * in-memory database and push the scheduled scrape far into the future so no network call happens.
 */
@SpringBootTest
class JobTrackerApplicationTests {

    @Test
    void contextLoads() {
        // Passes if every bean can be created and injected without error.
    }
}
