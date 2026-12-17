package com.wealthledger.portfolio.audit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.wealthledger.portfolio.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Coverage for the ADMIN-only {@code /audit} trail: a write records an entry, the endpoint
 * surfaces it, and non-admins are forbidden.
 */
class AuditIT extends AbstractIntegrationTest {

    private final RequestPostProcessor admin = basic("admin", "admin123");
    private final RequestPostProcessor advisor1 = basic("advisor1", "advisor123");

    @Test
    void writeIsRecordedAndRetrievableByEntityAndId() throws Exception {
        // Create a security as admin -> AuditService records CREATE/Security/<symbol>.
        mockMvc.perform(post("/securities")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"symbol":"AUDIT1","name":"Audit Trail Security","assetClass":"EQUITY","lastPrice":10.00,"priceDate":"2026-12-16"}
                                """))
                .andExpect(status().isCreated());

        MvcResult result = mockMvc.perform(get("/audit")
                        .with(admin)
                        .param("entity", "Security")
                        .param("entityId", "AUDIT1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        JsonNode content = root.get("content");
        org.junit.jupiter.api.Assertions.assertTrue(root.get("totalElements").asLong() >= 1,
                "expected at least one audit entry for Security/AUDIT1");
        org.junit.jupiter.api.Assertions.assertTrue(content.size() >= 1, "expected at least one audit entry");
        JsonNode entry = content.get(0);
        org.junit.jupiter.api.Assertions.assertEquals("Security", entry.get("entity").asText());
        org.junit.jupiter.api.Assertions.assertEquals("AUDIT1", entry.get("entityId").asText());
        org.junit.jupiter.api.Assertions.assertEquals("CREATE", entry.get("action").asText());
        org.junit.jupiter.api.Assertions.assertEquals("admin", entry.get("username").asText());
    }

    @Test
    void advisorIsForbiddenFromAuditTrail() throws Exception {
        mockMvc.perform(get("/audit").with(advisor1))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void adminListReturnsPageResponseWithContent() throws Exception {
        mockMvc.perform(get("/audit").with(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").isNumber())
                .andExpect(jsonPath("$.totalPages").isNumber());
    }
}
