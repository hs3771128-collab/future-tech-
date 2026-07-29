package com.futuretech.finance.domain;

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
import java.util.UUID;

@Entity
@Table(name = "fee_invoices")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeeInvoice {
    
    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(name = "student_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID studentId;
    
    @Column(name = "enrollment_id")
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID enrollmentId;
    
    @Column(name = "invoice_number", nullable = false, unique = true)
    private String invoiceNumber;
    
    @Column(name = "description")
    private String description;
    
    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;
    
    @Column(name = "paid_amount", precision = 10, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;
    
    @Column(name = "payment_status", nullable = false)
    private String paymentStatus = "PENDING";
    
    @Column(nullable = false)
    private LocalDate dueDate;
    
    private LocalDate paymentDate;
    
    private String paymentReference;
    
    @Column(name = "receipt_url")
    private String receiptUrl;

    @Column(name = "semester_number")
    private int semesterNumber;

    @Column(name = "payment_method")
    private String paymentMethod;

    @Column(name = "transaction_id")
    private String transactionId;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (invoiceNumber == null) {
            invoiceNumber = "INV-" + System.currentTimeMillis();
        }
    }
    
    public void markAsPaid(String reference) {
        this.paymentStatus = "PAID";
        this.paidAmount = this.totalAmount;
        this.paymentDate = LocalDate.now();
        this.paymentReference = reference;
    }

    // Missing setter methods for Lombok compatibility
    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // Missing getter methods for Lombok compatibility
    public BigDecimal getTotalAmount() {
        return this.totalAmount;
    }

    public BigDecimal getPaidAmount() {
        return this.paidAmount;
    }

    public String getPaymentStatus() {
        return this.paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    public void setPaymentReference(String paymentReference) {
        this.paymentReference = paymentReference;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public void setReceiptUrl(String receiptUrl) {
        this.receiptUrl = receiptUrl;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.paidAmount = paidAmount;
    }

    public int getSemesterNumber() {
        return this.semesterNumber;
    }

    public void setSemesterNumber(int semesterNumber) {
        this.semesterNumber = semesterNumber;
    }
}
