package com.futuretech.counselor.infrastructure.persistence;

import com.futuretech.counselor.domain.Conversion;
import com.futuretech.generator.domain.Lead;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversionRepository extends JpaRepository<Conversion, UUID> {
    Optional<Conversion> findByLead(Lead lead);
    List<Conversion> findByCounselorIdOrderByCreatedAtDesc(UUID counselorId);
    long countByCounselorId(UUID counselorId);
    long countByCounselorIdAndAdmissionDateBetween(UUID counselorId, LocalDate start, LocalDate end);
}
