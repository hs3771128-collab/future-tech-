package com.futuretech.lms.api.dto;

import java.util.UUID;

public record AssignmentSubmitResponse(
    String message,
    String fileUrl
) {
    public static AssignmentSubmitResponse success(String fileUrl) {
        return new AssignmentSubmitResponse("Assignment submitted successfully", fileUrl);
    }
}
