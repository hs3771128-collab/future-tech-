package com.futuretech.academics.infrastructure.persistence;

import com.futuretech.academics.domain.Enrollment;
import com.futuretech.academics.domain.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    List<Enrollment> findByStudentId(UUID studentId);
    List<Enrollment> findByStudentIdOrderByCreatedAtDesc(UUID studentId);
    List<Enrollment> findByStatus(EnrollmentStatus status);
    
    // New methods for eligibility checking
    boolean existsByStudentIdAndProgramIdAndStatus(UUID studentId, UUID programId, EnrollmentStatus status);
    boolean existsByStudentIdAndProgramIdAndStatusIn(UUID studentId, UUID programId, List<EnrollmentStatus> statuses);
    long countByProgramIdAndStatus(UUID programId, EnrollmentStatus status);
    
    // Methods for admin management
    List<Enrollment> findByProgramId(UUID programId);
    List<Enrollment> findByProgramIdAndStatus(UUID programId, EnrollmentStatus status);
    List<Enrollment> findAllByOrderByCreatedAtDesc();
}
