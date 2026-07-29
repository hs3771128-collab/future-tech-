package com.futuretech.lms.infrastructure.persistence;

import com.futuretech.lms.domain.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, UUID> {
    Optional<QuizAttempt> findByStudentIdAndQuizId(UUID studentId, UUID quizId);
    List<QuizAttempt> findByStudentId(UUID studentId);
    List<QuizAttempt> findByQuizId(UUID quizId);
}
