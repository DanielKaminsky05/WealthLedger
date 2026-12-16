package com.wealthledger.portfolio.audit;

import com.wealthledger.portfolio.domain.AuditLog;
import com.wealthledger.portfolio.repository.AuditLogRepository;
import com.wealthledger.portfolio.security.CurrentUser;
import org.springframework.stereotype.Service;

/**
 * Records every write to the {@link AuditLog}. Called by the feature services on each mutation.
 */
@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final CurrentUser currentUser;

    public AuditService(AuditLogRepository auditLogRepository, CurrentUser currentUser) {
        this.auditLogRepository = auditLogRepository;
        this.currentUser = currentUser;
    }

    public void record(String action, String entity, Object entityId, String details) {
        String who = currentUser.username();
        String id = entityId == null ? null : String.valueOf(entityId);
        auditLogRepository.save(new AuditLog(who, action, entity, id, details));
    }

    public void record(String action, String entity, Object entityId) {
        record(action, entity, entityId, null);
    }
}
