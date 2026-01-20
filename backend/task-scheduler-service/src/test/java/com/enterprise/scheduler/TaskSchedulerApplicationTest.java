package com.enterprise.scheduler;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Main application context test
 */
@SpringBootTest
@ActiveProfiles("test")
class TaskSchedulerApplicationTest {

    @Test
    void contextLoads() {
        // Verify that the Spring context loads successfully
    }
}
