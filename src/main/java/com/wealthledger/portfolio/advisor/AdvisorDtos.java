package com.wealthledger.portfolio.advisor;

import com.wealthledger.portfolio.domain.Advisor;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Request/response DTOs for the advisor endpoints. */
public final class AdvisorDtos {

    private AdvisorDtos() {
    }

    public record AdvisorRequest(
            @NotBlank String name,
            @NotBlank @Email String email) {
    }

    public record AdvisorResponse(Long id, String name, String email) {
        public static AdvisorResponse from(Advisor advisor) {
            return new AdvisorResponse(advisor.getId(), advisor.getName(), advisor.getEmail());
        }
    }
}
