package com.futuretech.lecturer.infrastructure.persistence;

import com.futuretech.lecturer.domain.CourseAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CourseAssignmentRepository extends JpaRepository<CourseAssignment, UUID> {
    List<CourseAssignment> findByLecturerId(UUID lecturerId);
    List<CourseAssignment> findByLecturerIdAndActiveTrue(UUID lecturerId);
    List<CourseAssignment> findBySubjectId(UUID subjectId);
    List<CourseAssignment> findBySubjectIdAndSemesterCodeAndActiveTrue(UUID subjectId, String semesterCode);
    Optional<CourseAssignment> findByLecturerIdAndSubjectIdAndSemesterCode(UUID lecturerId, UUID subjectId, String semesterCode);
}
