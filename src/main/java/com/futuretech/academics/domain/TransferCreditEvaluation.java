package com.futuretech.academics.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "transfer_credit_evaluations")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferCreditEvaluation {

    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Column(name = "student_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID studentId;

    @Column(name = "enrollment_id")
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID enrollmentId;

    @Column(name = "prior_institution", nullable = false)
    private String priorInstitution;

    @Column(name = "total_credits_claimed", nullable = false)
    private int totalCreditsClaimed;

    @Column(name = "credits_approved")
    @Builder.Default
    private int creditsApproved = 0;

    @Column(name = "transcript_file_url")
    private String transcriptFileUrl;

    @Column(nullable = false)
    @Builder.Default
    private String status = "PENDING";

    @Column(name = "evaluated_by")
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID evaluatedBy;

    @Column(name = "evaluated_at")
    private LocalDateTime evaluatedAt;

    @Column(length = 500)
    private String remarks;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    public void approve(UUID adminId, int approvedCredits, String remarks) {
        this.creditsApproved = approvedCredits;
        this.status = "APPROVED";
        this.evaluatedBy = adminId;
        this.evaluatedAt = LocalDateTime.now();
        this.remarks = remarks;
    }

    public void reject(UUID adminId, String remarks) {
        this.status = "REJECTED";
        this.evaluatedBy = adminId;
        this.evaluatedAt = LocalDateTime.now();
        this.remarks = remarks;
    }

    public void linkToEnrollment(UUID enrollmentId) {
        this.enrollmentId = enrollmentId;
    }
}
