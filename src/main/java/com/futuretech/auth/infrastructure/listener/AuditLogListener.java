package com.futuretech.auth.infrastructure.listener;

import com.futuretech.auth.infrastructure.persistence.AuditLogRepository;
import com.futuretech.shared.domain.audit.AuditLog;
import com.futuretech.shared.infrastructure.event.AuditEventData;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AuditLogListener {

    private final AuditLogRepository auditLogRepository;

    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleAuditEvent(AuditEventData event) {
        AuditLog log = AuditLog.builder()
            .eventType(event.getEventType())
            .userId(event.getUserId())
            .username(event.getUsername())
            .ipAddress(truncate(event.getIpAddress(), 45))
            .userAgent(truncate(event.getUserAgent(), 500))
            .requestPath(truncate(event.getRequestPath(), 500))
            .httpMethod(event.getHttpMethod())
            .success(event.getSuccess())
            .exceptionMessage(truncate(event.getExceptionMessage(), 1000))
            .build();
        auditLogRepository.save(log);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
