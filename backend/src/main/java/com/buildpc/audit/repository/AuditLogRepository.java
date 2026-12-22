package com.buildpc.audit.repository;

import com.buildpc.audit.entity.AuditLog;
import org.springframework.data.repository.Repository;

// Why: the base type has no delete methods, because the log is append-only.
public interface AuditLogRepository extends Repository<AuditLog, Long> {

    AuditLog save(AuditLog entry);
}
