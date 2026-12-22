package com.buildpc.audit.repository;

import java.time.Instant;

import com.buildpc.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

// Why: the base type has no delete methods, because the log is append-only.
public interface AuditLogRepository extends Repository<AuditLog, Long> {

    AuditLog save(AuditLog entry);

    @Query("""
            select e from AuditLog e
             where e.actorEmail like :pattern escape '\\'
               and (:action = '' or e.action = :action)
               and e.createdAt >= :from and e.createdAt < :until
            """)
    Page<AuditLog> search(String pattern, String action, Instant from, Instant until, Pageable page);
}
