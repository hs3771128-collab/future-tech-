package com.futuretech.auth.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyPinRequest(
    @NotBlank @Pattern(regexp = "^\\d{4}$", message = "PIN must be 4 digits") String pinCode
) {}
