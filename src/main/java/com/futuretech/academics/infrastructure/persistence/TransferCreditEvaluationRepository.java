package com.futuretech.academics.infrastructure.persistence;

import com.futuretech.academics.domain.TransferCreditEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransferCreditEvaluationRepository extends JpaRepository<TransferCreditEvaluation, UUID> {

    List<TransferCreditEvaluation> findByStudentId(UUID studentId);

    List<TransferCreditEvaluation> findByStudentIdAndStatus(UUID studentId, String status);

    Optional<TransferCreditEvaluation> findByEnrollmentId(UUID enrollmentId);

    List<TransferCreditEvaluation> findByStatus(String status);

    Optional<TransferCreditEvaluation> findTopByStudentIdAndStatusOrderByCreatedAtDesc(UUID studentId, String status);
}
