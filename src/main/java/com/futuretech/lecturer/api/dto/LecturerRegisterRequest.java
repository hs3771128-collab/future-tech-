package com.futuretech.lecturer.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LecturerRegisterRequest(
    @NotBlank String name,
    @NotBlank @Email String email,
    @NotBlank String department,
    @NotBlank String designation,
    String phone,
    @NotBlank String password
) {}
