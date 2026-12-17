package com.wealthledger.portfolio.advisor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.wealthledger.portfolio.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * CRUD + error-branch coverage for the ADMIN-only {@code /advisors} endpoints.
 * Uses unique emails so it never collides with the seeded advisors (Priya, Marcus).
 */
class AdvisorCrudIT extends AbstractIntegrationTest {

    private final RequestPostProcessor admin = basic("admin", "admin123");

    private String body(String name, String email) {
        return """
                {"name":"%s","email":"%s"}
                """.formatted(name, email);
    }

    @Test
    void createThenGetReturnsAdvisor() throws Exception {
        MvcResult created = mockMvc.perform(post("/advisors")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Nadia Okonkwo", "nadia.crud@example.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Nadia Okonkwo"))
                .andExpect(jsonPath("$.email").value("nadia.crud@example.com"))
                .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/advisors/" + id).with(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) id))
                .andExpect(jsonPath("$.name").value("Nadia Okonkwo"))
                .andExpect(jsonPath("$.email").value("nadia.crud@example.com"));
    }

    @Test
    void listReturnsPageResponseShape() throws Exception {
        mockMvc.perform(get("/advisors").with(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").isNumber());
    }

    @Test
    void updateChangesName() throws Exception {
        MvcResult created = mockMvc.perform(post("/advisors")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Olivia Before", "olivia.update@example.com")))
                .andExpect(status().isCreated())
                .andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/advisors/" + id)
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Olivia After", "olivia.update@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) id))
                .andExpect(jsonPath("$.name").value("Olivia After"));
    }

    @Test
    void deleteThenGetReturnsNotFound() throws Exception {
        MvcResult created = mockMvc.perform(post("/advisors")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Temp Gone", "temp.delete@example.com")))
                .andExpect(status().isCreated())
                .andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/advisors/" + id).with(admin))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/advisors/" + id).with(admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void createWithDuplicateEmailConflicts() throws Exception {
        mockMvc.perform(post("/advisors")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("First Dup", "dup.email@example.com")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/advisors")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Second Dup", "dup.email@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void createWithInvalidBodyFailsValidation() throws Exception {
        MvcResult result = mockMvc.perform(post("/advisors")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("", "not-an-email")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andReturn();

        JsonNode fieldErrors = objectMapper.readTree(result.getResponse().getContentAsString()).get("fieldErrors");
        org.junit.jupiter.api.Assertions.assertTrue(fieldErrors.size() > 0, "fieldErrors must be non-empty");
    }
}
