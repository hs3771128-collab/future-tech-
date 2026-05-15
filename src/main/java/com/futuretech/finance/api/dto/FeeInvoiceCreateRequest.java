package com.futuretech.finance.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FeeInvoiceCreateRequest(
    @NotNull(message = "Student ID is required")
    String studentId,
    
    String enrollmentId,
    
    @NotBlank(message = "Invoice number is required")
    String invoiceNumber,
    
    @NotBlank(message = "Description is required")
    String description,
    
    @NotNull(message = "Total amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    BigDecimal totalAmount,
    
    @NotNull(message = "Due date is required")
    LocalDate dueDate
) {}
