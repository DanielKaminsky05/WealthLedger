package com.wealthledger.portfolio.repository;

import com.wealthledger.portfolio.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    Page<AuditLog> findByEntityAndEntityId(String entity, String entityId, Pageable pageable);
}
