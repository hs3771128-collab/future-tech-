package com.futuretech.academics.api.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for admin payment verification.
 * Admin approves or rejects the payment.
 */
public record PaymentVerificationRequest(
    
    @NotNull(message = "Approval status is required")
    Boolean approved,
    
    String remarks
) {}
