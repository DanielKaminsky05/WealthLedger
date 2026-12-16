package com.wealthledger.portfolio.audit;

import com.wealthledger.portfolio.domain.AuditLog;
import java.time.Instant;

/** Response DTOs for the audit endpoints. */
public final class AuditDtos {

    private AuditDtos() {
    }

    public record AuditResponse(
            Long id,
            String username,
            String action,
            String entity,
            String entityId,
            Instant timestamp,
            String details) {

        public static AuditResponse from(AuditLog log) {
            return new AuditResponse(
                    log.getId(),
                    log.getUsername(),
                    log.getAction(),
                    log.getEntity(),
                    log.getEntityId(),
                    log.getTimestamp(),
                    log.getDetails());
        }
    }
}
