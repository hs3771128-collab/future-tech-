package com.futuretech.finance.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FeeInvoiceUpdateRequest(
    String description,
    
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    BigDecimal totalAmount,
    
    LocalDate dueDate
) {}
