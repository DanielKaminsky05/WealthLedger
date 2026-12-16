package com.wealthledger.portfolio.client;

import com.wealthledger.portfolio.domain.Client;
import com.wealthledger.portfolio.domain.RiskProfile;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Request/response DTOs for the client endpoints. */
public final class ClientDtos {

    private ClientDtos() {
    }

    public record ClientRequest(
            @NotBlank String name,
            @NotNull Long advisorId,
            @NotNull RiskProfile riskProfile) {
    }

    public record ClientResponse(
            Long id,
            String name,
            Long advisorId,
            String advisorName,
            RiskProfile riskProfile) {
        public static ClientResponse from(Client client) {
            return new ClientResponse(
                    client.getId(),
                    client.getName(),
                    client.getAdvisor().getId(),
                    client.getAdvisor().getName(),
                    client.getRiskProfile());
        }
    }
}
