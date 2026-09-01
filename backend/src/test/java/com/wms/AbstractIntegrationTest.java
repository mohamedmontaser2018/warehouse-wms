package com.wms;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Base class for tests that boot the full Spring context against the real
 * warehouse_wms_test Postgres database (see
 * src/test/resources/application-test.yml). No mocks, no H2, no
 * Testcontainers - the same WSL2 Postgres instance the dev profile targets,
 * just a dedicated *_test database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {
}
