package com.wealthledger.portfolio;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wealthledger.portfolio.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

/**
 * Smoke tests. Context load proves Flyway V1+V2 ran and that the JPA entity mappings validate
 * against the migrated schema (ddl-auto=validate). The securities check proves the seed data
 * is present and the paginated JSON shape is as expected.
 */
class PortfolioApplicationTests extends AbstractIntegrationTest {

    @Test
    void contextLoads() {
        // If the Spring context (Flyway migrations + hibernate validate + DataInitializer)
        // boots successfully, this test passes.
    }

    @Test
    void listSecuritiesReturnsAllSeededSecurities() throws Exception {
        mockMvc.perform(get("/securities").with(basic("admin", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(20))
                .andExpect(jsonPath("$.content").isArray());
    }
}
