package com.futuretech.lms.infrastructure.persistence;

import com.futuretech.lms.domain.CourseResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CourseResultRepository extends JpaRepository<CourseResult, UUID> {
    List<CourseResult> findByStudentIdOrderBySemesterNumber(UUID studentId);
    List<CourseResult> findByStudentIdAndSemesterNumber(UUID studentId, int semesterNumber);
    Optional<CourseResult> findByStudentIdAndSubjectIdAndEnrollmentId(UUID studentId, UUID subjectId, UUID enrollmentId);
}
