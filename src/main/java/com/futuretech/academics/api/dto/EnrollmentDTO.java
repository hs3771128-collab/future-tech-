package com.futuretech.academics.api.dto;

import com.futuretech.academics.domain.enums.EnrollmentStatus;
import com.futuretech.academics.domain.enums.AdmissionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record EnrollmentDTO(
    UUID id,
    UUID studentId,
    UUID programId,
    Integer entrySemester,
    EnrollmentStatus status,
    AdmissionType admissionType,
    String paymentStatus,
    BigDecimal feeAmount,
    BigDecimal paidAmount,
    String invoiceNumber,
    String paymentReference,
    LocalDate paymentDate,
    Set<UUID> subjectIds,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    String paymentMethod,
    String transactionId,
    String receiptUrl,
    LocalDateTime paymentSubmittedAt,
    LocalDateTime paymentVerifiedAt,
    LocalDateTime activatedAt,
    UUID verifiedBy,
    String rejectionReason,
    String adminRemarks,
    String studentName,
    String studentRollNumber,
    String programName,
    int currentStep,
    int semesterNumber
) {}
