package com.wealthledger.portfolio.account;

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
 * CRUD + error-branch coverage for {@code /accounts} as advisor1 (manages clients 1-3).
 * Advisor2 owns client 4 (accounts 6,7) and client 5 (account 8), which must never appear.
 */
class AccountCrudIT extends AbstractIntegrationTest {

    private final RequestPostProcessor advisor1 = basic("advisor1", "advisor123");

    private String body(long clientId, String type, String cashBalance) {
        return """
                {"clientId":%d,"type":"%s","cashBalance":%s}
                """.formatted(clientId, type, cashBalance);
    }

    @Test
    void createThenGetAccountForOwnClient() throws Exception {
        MvcResult created = mockMvc.perform(post("/accounts")
                        .with(advisor1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(1, "TFSA", "12500.00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.clientId").value(1))
                .andExpect(jsonPath("$.type").value("TFSA"))
                .andExpect(jsonPath("$.cashBalance").value(12500.00))
                .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/accounts/" + id).with(advisor1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) id))
                .andExpect(jsonPath("$.clientId").value(1));
    }

    @Test
    void listIsScopedToAdvisorsOwnAccounts() throws Exception {
        MvcResult result = mockMvc.perform(get("/accounts").with(advisor1)
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andReturn();

        JsonNode content = objectMapper.readTree(result.getResponse().getContentAsString()).get("content");
        org.junit.jupiter.api.Assertions.assertTrue(content.size() > 0, "advisor1 should see some accounts");
        // advisor1 manages clients 1,2,3 only. advisor2's clients (4,5) must never appear.
        for (JsonNode account : content) {
            long clientId = account.get("clientId").asLong();
            org.junit.jupiter.api.Assertions.assertTrue(clientId == 1 || clientId == 2 || clientId == 3,
                    "unexpected clientId in advisor1 scope: " + clientId);
        }
    }

    @Test
    void updateChangesCashBalance() throws Exception {
        MvcResult created = mockMvc.perform(post("/accounts")
                        .with(advisor1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(2, "RRSP", "1000.00")))
                .andExpect(status().isCreated())
                .andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/accounts/" + id)
                        .with(advisor1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(2, "RRSP", "9999.99")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) id))
                .andExpect(jsonPath("$.cashBalance").value(9999.99));
    }

    @Test
    void createForNonExistentClientNotFound() throws Exception {
        mockMvc.perform(post("/accounts")
                        .with(advisor1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(999999, "TFSA", "100.00")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void createWithNegativeCashBalanceFailsValidation() throws Exception {
        mockMvc.perform(post("/accounts")
                        .with(advisor1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(1, "TFSA", "-50.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }
}
