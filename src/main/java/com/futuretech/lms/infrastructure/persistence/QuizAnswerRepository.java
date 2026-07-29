package com.futuretech.lms.infrastructure.persistence;

import com.futuretech.lms.domain.QuizAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface QuizAnswerRepository extends JpaRepository<QuizAnswer, UUID> {
    List<QuizAnswer> findByQuizAttemptId(UUID quizAttemptId);
}
