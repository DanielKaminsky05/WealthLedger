package com.wealthledger.portfolio.trade;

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
 * Exercises the real place/settle trade flow as advisor1 (manages clients 1-3, accounts 1-5).
 *
 * <p>Account 1 (TFSA, client 1) starts with cashBalance 50000 and holds XBB/ZAG/RY.</p>
 */
class TradeLifecycleIT extends AbstractIntegrationTest {

    private final RequestPostProcessor advisor1 = basic("advisor1", "advisor123");

    private String tradeBody(String symbol, String side, String qty, String price, String date) {
        return """
                {"symbol":"%s","side":"%s","quantity":%s,"price":%s,"tradeDate":"%s"}
                """.formatted(symbol, side, qty, price, date);
    }

    @Test
    void placeValidBuyReturnsPendingTrade() throws Exception {
        mockMvc.perform(post("/accounts/1/trades")
                        .with(advisor1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tradeBody("AAPL", "BUY", "10", "231", "2026-12-16")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.accountId").value(1))
                .andExpect(jsonPath("$.symbol").value("AAPL"))
                .andExpect(jsonPath("$.side").value("BUY"))
                .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    void settleBuyUpdatesPositionsAndCash() throws Exception {
        // Capture cash before the trade so the assertion is independent of other tests' mutations.
        MvcResult before = mockMvc.perform(get("/accounts/1").with(advisor1))
                .andExpect(status().isOk())
                .andReturn();
        java.math.BigDecimal cashBefore = objectMapper.readTree(before.getResponse().getContentAsString())
                .get("cashBalance").decimalValue();

        // Place a modest BUY: 10 AAPL @ 231 = 2310 gross, fits the account's cash.
        MvcResult placed = mockMvc.perform(post("/accounts/1/trades")
                        .with(advisor1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tradeBody("AAPL", "BUY", "10", "231", "2026-12-16")))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode placedBody = objectMapper.readTree(placed.getResponse().getContentAsString());
        long tradeId = placedBody.get("id").asLong();

        // Settle it.
        mockMvc.perform(post("/trades/" + tradeId + "/settle").with(advisor1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SETTLED"));

        // Position now shows AAPL with marketValue = qty * lastPrice (10 * 231.5 = 2315).
        MvcResult positions = mockMvc.perform(get("/accounts/1/positions").with(advisor1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.symbol=='AAPL')]").exists())
                .andReturn();
        JsonNode positionsBody = objectMapper.readTree(positions.getResponse().getContentAsString());
        JsonNode aapl = null;
        for (JsonNode node : positionsBody) {
            if ("AAPL".equals(node.get("symbol").asText())) {
                aapl = node;
                break;
            }
        }
        org.junit.jupiter.api.Assertions.assertNotNull(aapl, "AAPL position should exist after settle");
        org.junit.jupiter.api.Assertions.assertEquals(0,
                new java.math.BigDecimal("10").compareTo(aapl.get("quantity").decimalValue()));
        org.junit.jupiter.api.Assertions.assertEquals(0,
                new java.math.BigDecimal("2315").compareTo(aapl.get("marketValue").decimalValue()));

        // Account cash reduced by exactly 10 * 231 = 2310.
        MvcResult account = mockMvc.perform(get("/accounts/1").with(advisor1))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode accountBody = objectMapper.readTree(account.getResponse().getContentAsString());
        java.math.BigDecimal cashAfter = accountBody.get("cashBalance").decimalValue();
        org.junit.jupiter.api.Assertions.assertEquals(0,
                cashBefore.subtract(new java.math.BigDecimal("2310")).compareTo(cashAfter),
                "cash should drop by the trade's gross amount");
    }

    @Test
    void buyExceedingCashIsUnprocessable() throws Exception {
        // 100000 shares of AAPL far exceeds account 1's cash.
        mockMvc.perform(post("/accounts/1/trades")
                        .with(advisor1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tradeBody("AAPL", "BUY", "100000", "231", "2026-12-16")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_CASH"));
    }

    @Test
    void sellMoreThanHeldIsUnprocessable() throws Exception {
        // Account 1 holds only 40 RY; selling 1000 must fail.
        mockMvc.perform(post("/accounts/1/trades")
                        .with(advisor1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tradeBody("RY", "SELL", "1000", "172", "2026-12-16")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_POSITION"));
    }

    @Test
    void settlingAnAlreadySettledTradeConflicts() throws Exception {
        MvcResult placed = mockMvc.perform(post("/accounts/1/trades")
                        .with(advisor1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tradeBody("ZAG", "BUY", "5", "13.6", "2026-12-16")))
                .andExpect(status().isCreated())
                .andReturn();
        long tradeId = objectMapper.readTree(placed.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/trades/" + tradeId + "/settle").with(advisor1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SETTLED"));

        // Second settle on a non-PENDING trade -> 409 CONFLICT.
        mockMvc.perform(post("/trades/" + tradeId + "/settle").with(advisor1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void clientSummaryHasThreeSlicesWithConservativeTargets() throws Exception {
        // Client 1 (Eleanor) is CONSERVATIVE -> targets EQUITY 30 / FIXED_INCOME 60 / CASH 10.
        MvcResult result = mockMvc.perform(get("/clients/1/summary").with(advisor1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value(1))
                .andExpect(jsonPath("$.riskProfile").value("CONSERVATIVE"))
                .andExpect(jsonPath("$.allocations.length()").value(3))
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        java.util.Map<String, JsonNode> byClass = new java.util.HashMap<>();
        for (JsonNode slice : body.get("allocations")) {
            byClass.put(slice.get("assetClass").asText(), slice);
            // actualPct must be present on every slice.
            org.junit.jupiter.api.Assertions.assertFalse(slice.get("actualPct").isNull(),
                    "actualPct present for " + slice.get("assetClass").asText());
        }

        org.junit.jupiter.api.Assertions.assertEquals(0,
                new java.math.BigDecimal("30").compareTo(byClass.get("EQUITY").get("targetPct").decimalValue()));
        org.junit.jupiter.api.Assertions.assertEquals(0,
                new java.math.BigDecimal("60").compareTo(byClass.get("FIXED_INCOME").get("targetPct").decimalValue()));
        org.junit.jupiter.api.Assertions.assertEquals(0,
                new java.math.BigDecimal("10").compareTo(byClass.get("CASH").get("targetPct").decimalValue()));
    }
}
