package com.futuretech.student.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record PersonalInfoUpdateRequest(
    String name,
    @Email String email,
    String phone,
    String address
) {}
