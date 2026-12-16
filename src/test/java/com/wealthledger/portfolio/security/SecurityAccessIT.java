package com.wealthledger.portfolio.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wealthledger.portfolio.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Role- and ownership-based access control over the real API via MockMvc + HTTP Basic.
 */
class SecurityAccessIT extends AbstractIntegrationTest {

    @Test
    void unauthenticatedClientsListIsUnauthorized() throws Exception {
        mockMvc.perform(get("/clients"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void badPasswordIsUnauthorized() throws Exception {
        mockMvc.perform(get("/clients").with(basic("advisor1", "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void advisorCanReadOwnClient() throws Exception {
        mockMvc.perform(get("/clients/1").with(basic("advisor1", "advisor123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.advisorId").value(1));
    }

    @Test
    void advisorCannotReadOtherAdvisorsClient() throws Exception {
        // Eleanor (client 1) belongs to advisor 1; advisor2 must be forbidden. KEY TEST.
        mockMvc.perform(get("/clients/1").with(basic("advisor2", "advisor123")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void advisorClientListIsScopedToOwnClients() throws Exception {
        // Advisor 1 owns clients 1, 2, 3.
        mockMvc.perform(get("/clients").with(basic("advisor1", "advisor123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void adminCanReadAnyClient() throws Exception {
        // Client 4 (Sofia) belongs to advisor 2; admin sees all.
        mockMvc.perform(get("/clients/4").with(basic("admin", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4));
    }

    @Test
    void clientCanReadOwnAccount() throws Exception {
        // Account 1 belongs to client 1 (client1 user).
        mockMvc.perform(get("/accounts/1").with(basic("client1", "client123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.clientId").value(1));
    }

    @Test
    void clientCannotReadAnotherClientsAccount() throws Exception {
        // Account 3 belongs to client 2; client1 must be forbidden.
        mockMvc.perform(get("/accounts/3").with(basic("client1", "client123")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void clientCannotCreateClient() throws Exception {
        // CLIENT role may not write clients (blocked by SecurityConfig POST rule).
        String body = """
                {"name":"New Guy","advisorId":1,"riskProfile":"BALANCED"}
                """;
        mockMvc.perform(post("/clients")
                        .with(basic("client1", "client123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void clientCannotAccessAdvisorsEndpoint() throws Exception {
        // /advisors/** is ADMIN-only.
        mockMvc.perform(get("/advisors").with(basic("client1", "client123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanReadAuditTrail() throws Exception {
        mockMvc.perform(get("/audit").with(basic("admin", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void advisorCannotReadAuditTrail() throws Exception {
        // /audit is ADMIN-only (@PreAuthorize).
        mockMvc.perform(get("/audit").with(basic("advisor1", "advisor123")))
                .andExpect(status().isForbidden());
    }
}
