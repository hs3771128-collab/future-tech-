package com.futuretech.canteen.api.dto;

import jakarta.validation.constraints.NotBlank;

public record OrderPaymentRequest(
    @NotBlank(message = "Payment reference is required")
    String paymentReference
) {}
