package com.futuretech.academics.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request DTO for student payment submission.
 * Student uploads receipt and provides payment details.
 */
public record PaymentSubmissionRequest(
    
    @NotBlank(message = "Payment method is required")
    String paymentMethod,
    
    @NotBlank(message = "Transaction ID is required")
    String transactionId,
    
    @NotNull(message = "Receipt URL is required")
    String receiptUrl
) {}
