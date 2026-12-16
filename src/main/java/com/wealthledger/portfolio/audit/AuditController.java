package com.wealthledger.portfolio.audit;

import com.wealthledger.portfolio.audit.AuditDtos.AuditResponse;
import com.wealthledger.portfolio.common.PageResponse;
import com.wealthledger.portfolio.domain.AuditLog;
import com.wealthledger.portfolio.repository.AuditLogRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only audit trail endpoint. ADMIN only.
 */
@RestController
@RequestMapping("/audit")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Audit", description = "Inspect the audit trail (ADMIN only)")
public class AuditController {

    private final AuditLogRepository auditLogRepository;

    public AuditController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping
    @Operation(summary = "List audit log entries, optionally filtered by entity and entity id")
    public PageResponse<AuditResponse> list(
            @RequestParam(required = false) String entity,
            @RequestParam(required = false) String entityId,
            Pageable pageable) {
        Page<AuditLog> page;
        if (StringUtils.hasText(entity) && StringUtils.hasText(entityId)) {
            page = auditLogRepository.findByEntityAndEntityId(entity, entityId, pageable);
        } else {
            page = auditLogRepository.findAll(pageable);
        }
        return PageResponse.from(page, AuditResponse::from);
    }
}
