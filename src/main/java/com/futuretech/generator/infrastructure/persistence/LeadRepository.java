package com.futuretech.generator.infrastructure.persistence;

import com.futuretech.generator.domain.Lead;
import com.futuretech.generator.domain.LeadSource;
import com.futuretech.generator.domain.LeadStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface LeadRepository extends JpaRepository<Lead, UUID> {
    List<Lead> findByAssignedToIdOrderByCreatedAtDesc(UUID assignedToId);
    List<Lead> findByGeneratedByIdOrderByCreatedAtDesc(UUID generatedById);
    List<Lead> findByStatusOrderByCreatedAtDesc(LeadStatus status);
    List<Lead> findAllByOrderByCreatedAtDesc();
    List<Lead> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);
    List<Lead> findByAssignedToIsNullAndStatusOrderByCreatedAtDesc(LeadStatus status);
    long countByStatus(LeadStatus status);
    long countByAssignedToId(UUID assignedToId);
    long countByAssignedToIdAndStatus(UUID assignedToId, LeadStatus status);
    long countByRegionId(UUID regionId);
    long countByRegionIdAndStatus(UUID regionId, LeadStatus status);
    long countByGeneratedById(UUID generatedById);
    long countBySource(LeadSource source);
    long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
    long countByGeneratedByIdAndCreatedAtBetween(UUID generatedById, LocalDateTime start, LocalDateTime end);
    long countByAssignedToIdAndCreatedAtBetween(UUID assignedToId, LocalDateTime start, LocalDateTime end);
}
