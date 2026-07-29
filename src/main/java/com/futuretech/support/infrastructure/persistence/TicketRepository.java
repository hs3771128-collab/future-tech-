package com.futuretech.support.infrastructure.persistence;

import com.futuretech.support.domain.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, UUID>, JpaSpecificationExecutor<Ticket> {

    @Query("SELECT COUNT(t) FROM Ticket t")
    Long nextTicketReferenceNumber();

    long countActiveByAssignedTo(UUID assignedTo);

    @Query("SELECT t FROM Ticket t WHERE t.reportedBy = :userId OR t.assignedTo = :userId ORDER BY t.createdAt DESC")
    List<Ticket> findByUser(@Param("userId") UUID userId);

    List<Ticket> findByReportedByOrderByCreatedAtDesc(UUID reportedBy);

    List<Ticket> findByAssignedToOrderByCreatedAtDesc(UUID assignedTo);

    List<Ticket> findByAssignedToAndStatusNot(UUID assignedTo, String status);

    List<Ticket> findAllByOrderByCreatedAtDesc();
}
