package com.futuretech.support.infrastructure.persistence;

import com.futuretech.support.domain.entity.TicketAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TicketAttachmentRepository extends JpaRepository<TicketAttachment, UUID> {
    List<TicketAttachment> findByTicketIdAndIsRemovedFalseOrderByCreatedAtAsc(UUID ticketId);
    long countByTicketIdAndIsRemovedFalse(UUID ticketId);
}
