package com.wealthledger.portfolio.securities;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wealthledger.portfolio.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * CRUD + error-branch coverage for {@code /securities} as admin.
 * Uses unseeded symbols (TEST*) so it never collides with the 20 seeded securities.
 */
class SecurityCrudIT extends AbstractIntegrationTest {

    private final RequestPostProcessor admin = basic("admin", "admin123");

    private String body(String symbol, String name, String assetClass, String lastPrice, String priceDate) {
        return """
                {"symbol":"%s","name":"%s","assetClass":"%s","lastPrice":%s,"priceDate":"%s"}
                """.formatted(symbol, name, assetClass, lastPrice, priceDate);
    }

    @Test
    void createThenGetSecurity() throws Exception {
        mockMvc.perform(post("/securities")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("TEST1", "Test One Equity", "EQUITY", "100.50", "2026-12-16")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.symbol").value("TEST1"))
                .andExpect(jsonPath("$.name").value("Test One Equity"))
                .andExpect(jsonPath("$.assetClass").value("EQUITY"))
                .andExpect(jsonPath("$.lastPrice").value(100.50));

        mockMvc.perform(get("/securities/TEST1").with(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("TEST1"))
                .andExpect(jsonPath("$.name").value("Test One Equity"));
    }

    @Test
    void updateChangesNameAndPrice() throws Exception {
        mockMvc.perform(post("/securities")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("TEST2", "Original Name", "FIXED_INCOME", "50.00", "2026-12-16")))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/securities/TEST2")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("TEST2", "Renamed Bond", "FIXED_INCOME", "55.25", "2026-12-17")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("TEST2"))
                .andExpect(jsonPath("$.name").value("Renamed Bond"))
                .andExpect(jsonPath("$.lastPrice").value(55.25));
    }

    @Test
    void deleteReturnsNoContentThenGetNotFound() throws Exception {
        mockMvc.perform(post("/securities")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("TEST3", "To Delete", "CASH", "1.00", "2026-12-16")))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/securities/TEST3").with(admin))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/securities/TEST3").with(admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void createDuplicateSymbolConflicts() throws Exception {
        // AAPL is seeded by Flyway V2.
        mockMvc.perform(post("/securities")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("AAPL", "Apple Dup", "EQUITY", "230.00", "2026-12-16")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void createInvalidSecurityFailsValidation() throws Exception {
        // Blank name and negative price both violate bean validation.
        mockMvc.perform(post("/securities")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("TEST4", "", "EQUITY", "-5.00", "2026-12-16")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }
}
