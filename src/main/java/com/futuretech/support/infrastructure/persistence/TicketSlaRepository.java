package com.futuretech.support.infrastructure.persistence;

import com.futuretech.support.domain.entity.TicketSla;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TicketSlaRepository extends JpaRepository<TicketSla, UUID> {
    Optional<TicketSla> findByTicketId(UUID ticketId);

    @Query("SELECT s FROM TicketSla s WHERE s.breachedResponse = false AND s.respondedAt IS NULL")
    List<TicketSla> findPendingResponse();

    @Query("SELECT s FROM TicketSla s WHERE s.breachedResolution = false AND s.resolvedAt IS NULL")
    List<TicketSla> findPendingResolution();

    @Query("SELECT COUNT(s) FROM TicketSla s WHERE s.breachedResponse = true OR s.breachedResolution = true")
    long countBreached();

    @Query("SELECT COUNT(s) FROM TicketSla s WHERE s.breachedResponse = false AND s.breachedResolution = false AND (s.respondedAt IS NULL OR s.resolvedAt IS NULL)")
    long countAtRisk();

    @Query("SELECT COUNT(s) FROM TicketSla s WHERE s.breachedResponse = false AND s.breachedResolution = false AND s.respondedAt IS NOT NULL AND s.resolvedAt IS NOT NULL")
    long countMet();
}
