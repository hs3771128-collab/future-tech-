package com.futuretech.academics.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record TransferCreditApproveRequest(

    @Min(value = 0, message = "Approved credits must be 0 or more")
    int approvedCredits,

    String remarks
) {}
