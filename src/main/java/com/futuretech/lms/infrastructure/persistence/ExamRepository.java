package com.futuretech.lms.infrastructure.persistence;

import com.futuretech.lms.domain.Exam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExamRepository extends JpaRepository<Exam, UUID> {
    List<Exam> findByCourseAssignmentId(UUID courseAssignmentId);
    List<Exam> findByCourseAssignmentIdAndActiveTrue(UUID courseAssignmentId);
    Optional<Exam> findByCourseAssignmentIdAndExamType(UUID courseAssignmentId, String examType);
    List<Exam> findByCourseAssignmentIdInAndActiveTrueOrderByExamDateAscStartTimeAsc(List<UUID> courseAssignmentIds);
}
