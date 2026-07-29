package com.futuretech.lms.infrastructure.persistence;

import com.futuretech.lms.domain.AssignmentSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, UUID> {
    List<AssignmentSubmission> findByAssignmentId(UUID assignmentId);
    Optional<AssignmentSubmission> findByStudentIdAndAssignmentId(UUID studentId, UUID assignmentId);
    List<AssignmentSubmission> findByStudentId(UUID studentId);
}
