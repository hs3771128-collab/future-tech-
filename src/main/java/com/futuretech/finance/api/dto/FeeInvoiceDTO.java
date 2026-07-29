package com.futuretech.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record FeeInvoiceDTO(
    UUID id,
    UUID studentId,
    UUID enrollmentId,
    String invoiceNumber,
    String description,
    BigDecimal totalAmount,
    BigDecimal paidAmount,
    String paymentStatus,
    String paymentReference,
    LocalDateTime paymentDate,
    LocalDateTime dueDate,
    LocalDateTime createdAt,
    String studentName,
    String studentRollNumber,
    String programName,
    Integer semester
) {
    public FeeInvoiceDTO(UUID id, UUID studentId, UUID enrollmentId, String invoiceNumber, BigDecimal totalAmount, BigDecimal paidAmount, String paymentStatus, LocalDate dueDate, String paymentReference, LocalDate paymentDate, LocalDateTime createdAt, String studentName, String studentRollNumber, String programName, Integer semester) {
        this(id, studentId, enrollmentId, invoiceNumber, null, totalAmount, paidAmount, paymentStatus, paymentReference, paymentDate != null ? paymentDate.atStartOfDay() : null, dueDate != null ? dueDate.atStartOfDay() : null, createdAt, studentName, studentRollNumber, programName, semester);
    }
}
