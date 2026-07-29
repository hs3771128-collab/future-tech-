package com.futuretech.support.application.service;

import com.futuretech.support.domain.entity.TicketAudit;
import com.futuretech.support.infrastructure.persistence.TicketAuditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuditService {

    private final TicketAuditRepository auditRepository;

    public AuditService(TicketAuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    @Transactional
    public void record(UUID ticketId, String action, String oldStatus, String newStatus, UUID changedBy, String comment) {
        TicketAudit audit = TicketAudit.builder()
                .ticketId(ticketId)
                .action(action)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .changedBy(changedBy)
                .comment(comment)
                .build();
        auditRepository.save(audit);
    }

    public List<TicketAudit> getAuditTrail(UUID ticketId) {
        return auditRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }
}
