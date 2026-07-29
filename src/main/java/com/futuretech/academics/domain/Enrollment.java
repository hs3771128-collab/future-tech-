package com.futuretech.academics.domain;

import com.futuretech.academics.domain.enums.AdmissionType;
import com.futuretech.academics.domain.enums.EnrollmentStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "enrollments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Enrollment {
    
    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID studentId;
    
    @Column(nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID programId;
    
    @Column(name = "entry_semester")
    private Integer entrySemester;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EnrollmentStatus status = EnrollmentStatus.INITIATED;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AdmissionType admissionType;
    
    @Column(name = "payment_status", nullable = false)
    private String paymentStatus = "PENDING";
    
    @Column(precision = 10, scale = 2)
    private BigDecimal feeAmount;
    
    @Column(precision = 10, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;
    
    private String invoiceNumber;
    
    private String paymentReference;
    
    @Column(name = "payment_date")
    private LocalDate paymentDate;
    
    @Column(name = "payment_method")
    private String paymentMethod;
    
    @Column(name = "transaction_id")
    private String transactionId;
    
    @Column(name = "receipt_url")
    private String receiptUrl;
    
    @Column(name = "current_step", nullable = false)
    private int currentStep = 1;
    
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    
    @Column(name = "eligibility_checked_at")
    private LocalDateTime eligibilityCheckedAt;
    
    @Column(name = "subjects_confirmed_at")
    private LocalDateTime subjectsConfirmedAt;
    
    @Column(name = "invoice_generated_at")
    private LocalDateTime invoiceGeneratedAt;
    
    @Column(name = "payment_submitted_at")
    private LocalDateTime paymentSubmittedAt;
    
    @Column(name = "payment_verified_at")
    private LocalDateTime paymentVerifiedAt;
    
    @Column(name = "verified_by")
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID verifiedBy;
    
    @Column(name = "activated_at")
    private LocalDateTime activatedAt;
    
    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;
    
    @Column(name = "admin_remarks", length = 500)
    private String adminRemarks;
    
    @ManyToMany
    @JoinTable(
        name = "enrollment_subjects",
        joinColumns = @JoinColumn(name = "enrollment_id"),
        inverseJoinColumns = @JoinColumn(name = "subject_id")
    )
    private Set<Subject> subjects = new HashSet<>();
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
    
    public void advanceTo(EnrollmentStatus newStatus) {
        this.status = newStatus;
        this.currentStep++;
        updateTimestamp(newStatus);
    }
    
    private void updateTimestamp(EnrollmentStatus status) {
        LocalDateTime now = LocalDateTime.now();
        switch (status) {
            case ELIGIBILITY_VERIFIED -> this.eligibilityCheckedAt = now;
            case SUBJECTS_CONFIRMED -> this.subjectsConfirmedAt = now;
            case INVOICE_GENERATED -> this.invoiceGeneratedAt = now;
            case PAYMENT_SUBMITTED -> this.paymentSubmittedAt = now;
            case PAYMENT_VERIFIED -> this.paymentVerifiedAt = now;
            case ACTIVE -> this.activatedAt = now;
        }
    }
    
    public void setCurrentStep(int step) {
        this.currentStep = step;
    }
    
    public void recordPayment(BigDecimal amount, String transactionId, String method, String receiptUrl) {
        this.paidAmount = amount;
        this.transactionId = transactionId;
        this.paymentMethod = method;
        this.receiptUrl = receiptUrl;
        this.paymentDate = LocalDate.now();
        this.paymentSubmittedAt = LocalDateTime.now();
        this.status = EnrollmentStatus.PAYMENT_SUBMITTED;
    }
    
    public void verifyPayment(UUID verifiedBy, String remarks) {
        this.paymentStatus = "PAID";
        this.verifiedBy = verifiedBy;
        this.adminRemarks = remarks;
        this.paymentVerifiedAt = LocalDateTime.now();
        this.status = EnrollmentStatus.PAYMENT_VERIFIED;
    }
    
    public void activate() {
        this.status = EnrollmentStatus.ACTIVE;
        this.activatedAt = LocalDateTime.now();
    }
    
    public void reject(String reason) {
        this.rejectionReason = reason;
        this.paymentStatus = "REJECTED";
    }

    public LocalDateTime getUpdatedAt() {
        return paymentVerifiedAt != null ? paymentVerifiedAt : createdAt;
    }

    public Integer getSemesterNumber() {
        return entrySemester;
    }

    // Setter methods for Lombok compatibility
    public void setStudentId(UUID studentId) {
        this.studentId = studentId;
    }

    public void setProgramId(UUID programId) {
        this.programId = programId;
    }

    public void setEntrySemester(Integer entrySemester) {
        this.entrySemester = entrySemester;
    }

    public void setStatus(EnrollmentStatus status) {
        this.status = status;
        updateTimestamp(status);
    }

    public void setAdmissionType(AdmissionType admissionType) {
        this.admissionType = admissionType;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public void setFeeAmount(BigDecimal feeAmount) {
        this.feeAmount = feeAmount;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = paidAmount;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
