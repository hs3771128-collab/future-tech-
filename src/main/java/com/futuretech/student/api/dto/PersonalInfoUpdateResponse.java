package com.futuretech.student.api.dto;

public record PersonalInfoUpdateResponse(
    String name,
    String email,
    String phone,
    String address
) {}
