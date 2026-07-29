package com.futuretech.lms.api.dto;

public record ExcuseResponse(
    Boolean success,
    String message,
    String error
) {
    public static ExcuseResponse successResponse() {
        return new ExcuseResponse(true, "Excuse submitted. Lecturer will review.", null);
    }
    public static ExcuseResponse error(String error) {
        return new ExcuseResponse(false, null, error);
    }
}
