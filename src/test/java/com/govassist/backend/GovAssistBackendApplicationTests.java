package com.govassist.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test: the whole application context starts (entities, repositories,
 * security, controllers). Uses the "test" profile (in-memory H2) so it passes
 * without a local PostgreSQL or any environment variables.
 */
@SpringBootTest
@ActiveProfiles("test")
class GovAssistBackendApplicationTests {

    @Test
    void contextLoads() {
    }

}
