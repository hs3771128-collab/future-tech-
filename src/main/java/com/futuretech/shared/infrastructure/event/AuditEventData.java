package com.futuretech.shared.infrastructure.event;

import com.futuretech.shared.domain.audit.AuditEvent;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
public class AuditEventData {
    private AuditEvent eventType;
    private String userId;
    private String username;
    private String ipAddress;
    private String userAgent;
    private String requestPath;
    private String httpMethod;
    private Boolean success;
    private String exceptionMessage;
}
