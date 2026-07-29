package com.futuretech.shared.infrastructure.event;

import com.futuretech.shared.domain.audit.AuditEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuditEventPublisher {

    private final ApplicationEventPublisher publisher;

    public void publish(AuditEvent eventType, String userId, String username,
                        String ipAddress, String userAgent, String requestPath,
                        String httpMethod, Boolean success, String exceptionMessage) {
        AuditEventData data = AuditEventData.builder()
            .eventType(eventType)
            .userId(userId)
            .username(username)
            .ipAddress(ipAddress)
            .userAgent(userAgent)
            .requestPath(requestPath)
            .httpMethod(httpMethod)
            .success(success)
            .exceptionMessage(exceptionMessage)
            .build();
        publisher.publishEvent(data);
    }
}
