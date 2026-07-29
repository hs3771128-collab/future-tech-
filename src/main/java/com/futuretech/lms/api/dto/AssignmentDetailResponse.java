package com.futuretech.lms.api.dto;

import com.futuretech.lms.domain.Assignment;
import com.futuretech.lms.domain.AssignmentSubmission;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AssignmentDetailResponse(
    UUID id,
    UUID courseAssignmentId,
    String title,
    String description,
    BigDecimal maxMarks,
    LocalDateTime dueDate,
    String attachmentUrl,
    AssignmentSubmissionResponse submission
) {
    public static AssignmentDetailResponse from(Assignment assignment, AssignmentSubmission submission) {
        return new AssignmentDetailResponse(
            assignment.getId(),
            assignment.getCourseAssignmentId(),
            assignment.getTitle(),
            assignment.getDescription(),
            assignment.getMaxMarks(),
            assignment.getDueDate(),
            assignment.getAttachmentUrl(),
            submission != null ? AssignmentSubmissionResponse.from(submission) : null
        );
    }
}
