package com.wealthledger.portfolio.realizedpnl;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.wealthledger.portfolio.support.AbstractIntegrationTest;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Exercises the realized P&L ledger produced when a SELL settles. Account 1 (advisor1) holds 40 RY
 * at avg_cost 160; selling 10 @ 170 realizes (170 - 160) * 10 = 100.
 */
class RealizedPnlIT extends AbstractIntegrationTest {

    private final RequestPostProcessor advisor1 = basic("advisor1", "advisor123");

    @Test
    void settledSellRecordsRealizedPnlEntry() throws Exception {
        String tradeBody = """
                {"symbol":"RY","side":"SELL","quantity":10,"price":170,"tradeDate":"2026-12-18"}
                """;
        MvcResult placed = mockMvc.perform(post("/accounts/1/trades")
                        .with(advisor1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tradeBody))
                .andExpect(status().isCreated())
                .andReturn();
        long tradeId = objectMapper.readTree(placed.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(post("/trades/" + tradeId + "/settle").with(advisor1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SETTLED"));

        MvcResult result = mockMvc.perform(get("/accounts/1/realized-pnl").with(advisor1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(1))
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());

        JsonNode ryEntry = null;
        for (JsonNode entry : body.get("entries")) {
            if ("RY".equals(entry.get("symbol").asText())) {
                ryEntry = entry;
                break;
            }
        }
        assertNotNull(ryEntry, "expected an RY realized-pnl entry after settling the sell");

        assertTrue(new BigDecimal("10").compareTo(ryEntry.get("quantity").decimalValue()) == 0,
                "quantity should be 10");
        assertTrue(new BigDecimal("1700").compareTo(ryEntry.get("proceeds").decimalValue()) == 0,
                "proceeds should be 1700");
        assertTrue(new BigDecimal("1600").compareTo(ryEntry.get("costBasis").decimalValue()) == 0,
                "costBasis should be 1600");
        assertTrue(new BigDecimal("100").compareTo(ryEntry.get("realizedPnl").decimalValue()) == 0,
                "realizedPnl should be 100");

        assertTrue(body.get("totalRealizedPnl").decimalValue().compareTo(new BigDecimal("100")) >= 0,
                "totalRealizedPnl should include at least 100");
    }

    @Test
    void accountWithNoSellsHasEmptyLedger() throws Exception {
        MvcResult result = mockMvc.perform(get("/accounts/2/realized-pnl").with(advisor1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(2))
                .andExpect(jsonPath("$.entries").isArray())
                .andExpect(jsonPath("$.entries").isEmpty())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertTrue(BigDecimal.ZERO.compareTo(body.get("totalRealizedPnl").decimalValue()) == 0,
                "totalRealizedPnl should be 0");
    }

    @Test
    void advisorCannotSeeAnotherAdvisorsAccount() throws Exception {
        mockMvc.perform(get("/accounts/8/realized-pnl").with(advisor1))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/accounts/1/realized-pnl"))
                .andExpect(status().isUnauthorized());
    }
}
