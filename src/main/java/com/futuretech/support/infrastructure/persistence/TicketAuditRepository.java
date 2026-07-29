package com.futuretech.support.infrastructure.persistence;

import com.futuretech.support.domain.entity.TicketAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TicketAuditRepository extends JpaRepository<TicketAudit, UUID> {
    List<TicketAudit> findByTicketIdOrderByCreatedAtAsc(UUID ticketId);
}
