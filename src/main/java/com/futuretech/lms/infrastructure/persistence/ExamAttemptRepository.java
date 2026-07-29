package com.futuretech.lms.infrastructure.persistence;

import com.futuretech.lms.domain.ExamAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, UUID> {
    Optional<ExamAttempt> findByStudentIdAndExamId(UUID studentId, UUID examId);
    List<ExamAttempt> findByStudentId(UUID studentId);
    List<ExamAttempt> findByExamId(UUID examId);
}
