package com.futuretech.lms.infrastructure.persistence;

import com.futuretech.lms.domain.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface QuizRepository extends JpaRepository<Quiz, UUID> {
    List<Quiz> findByCourseAssignmentId(UUID courseAssignmentId);
    List<Quiz> findByCourseAssignmentIdAndActiveTrue(UUID courseAssignmentId);
}
