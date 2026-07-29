package com.futuretech.academics.api.dto;

import com.futuretech.academics.domain.TransferCreditEvaluation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferCreditEvaluationDTO {
    private UUID id;
    private UUID studentId;
    private String studentName;
    private UUID enrollmentId;
    private String priorInstitution;
    private int totalCreditsClaimed;
    private int creditsApproved;
    private String transcriptFileUrl;
    private String status;
    private UUID evaluatedBy;
    private LocalDateTime evaluatedAt;
    private String remarks;
    private LocalDateTime createdAt;

    public static TransferCreditEvaluationDTO from(TransferCreditEvaluation eval, String studentName) {
        return TransferCreditEvaluationDTO.builder()
                .id(eval.getId())
                .studentId(eval.getStudentId())
                .studentName(studentName)
                .enrollmentId(eval.getEnrollmentId())
                .priorInstitution(eval.getPriorInstitution())
                .totalCreditsClaimed(eval.getTotalCreditsClaimed())
                .creditsApproved(eval.getCreditsApproved())
                .transcriptFileUrl(eval.getTranscriptFileUrl())
                .status(eval.getStatus())
                .evaluatedBy(eval.getEvaluatedBy())
                .evaluatedAt(eval.getEvaluatedAt())
                .remarks(eval.getRemarks())
                .createdAt(eval.getCreatedAt())
                .build();
    }
}
