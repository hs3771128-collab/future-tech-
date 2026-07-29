package com.futuretech.finance.api.dto;

import jakarta.validation.constraints.NotBlank;

public record SemesterPaymentRequest(
    @NotBlank(message = "Payment method is required")
    String paymentMethod,

    @NotBlank(message = "Transaction ID is required")
    String transactionId,

    @NotBlank(message = "Receipt URL is required")
    String receiptUrl
) {}
