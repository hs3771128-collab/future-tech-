package com.futuretech.auth.infrastructure.persistence;

import com.futuretech.shared.domain.audit.AuditEvent;
import com.futuretech.shared.domain.audit.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    List<AuditLog> findByUserIdOrderByCreatedAtDesc(String userId);
    List<AuditLog> findByEventTypeAndCreatedAtAfter(AuditEvent eventType, LocalDateTime after);
    long countByEventTypeAndCreatedAtAfter(AuditEvent eventType, LocalDateTime after);
    long countByUserIdAndEventTypeAndCreatedAtAfter(String userId, AuditEvent eventType, LocalDateTime after);
}
