package com.futuretech.lms.infrastructure.persistence;

import com.futuretech.lms.domain.ExamAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExamAnswerRepository extends JpaRepository<ExamAnswer, UUID> {
    List<ExamAnswer> findByExamAttemptId(UUID examAttemptId);
    Optional<ExamAnswer> findByExamAttemptIdAndQuestionId(UUID examAttemptId, UUID questionId);
}
