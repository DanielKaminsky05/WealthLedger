package com.wealthledger.portfolio.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base for integration & security tests.
 *
 * <p>Boots the full Spring context against a real PostgreSQL. The container uses the
 * <em>singleton container</em> pattern: it is started once in a static initializer and is never
 * stopped by the JUnit lifecycle, so the single cached Spring context stays wired to the same
 * database across every integration test class (letting JUnit manage a static {@code @Container}
 * stops/restarts it between classes and leaves the cached context pointing at a dead port).</p>
 *
 * <p>Flyway runs V1 (schema) + V2 (seed) on the container, and {@code DataInitializer} seeds the
 * auth users. Hibernate is configured with {@code ddl-auto=validate}, so simply loading the context
 * proves the entity mappings match the migrated schema.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractIntegrationTest {

    @ServiceConnection
    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    /** HTTP Basic request post-processor for the given credentials. */
    protected static RequestPostProcessor basic(String username, String password) {
        return SecurityMockMvcRequestPostProcessors.httpBasic(username, password);
    }
}
