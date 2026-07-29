package com.futuretech.support.infrastructure.persistence;

import com.futuretech.support.domain.entity.TicketForwarding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TicketForwardingRepository extends JpaRepository<TicketForwarding, UUID> {

    List<TicketForwarding> findByForwardedToDepartmentAndStatusOrderByCreatedAtDesc(String department, String status);

    List<TicketForwarding> findByTicketIdOrderByCreatedAtDesc(UUID ticketId);

    boolean existsByTicketIdAndForwardedToDepartmentAndStatus(UUID ticketId, String department, String status);
}
