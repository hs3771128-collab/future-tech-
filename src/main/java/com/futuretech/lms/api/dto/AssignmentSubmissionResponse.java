package com.futuretech.lms.api.dto;

import com.futuretech.lms.domain.AssignmentSubmission;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AssignmentSubmissionResponse(
    UUID id,
    String submissionUrl,
    String studentComments,
    String status,
    BigDecimal marksObtained,
    String lecturerFeedback,
    LocalDateTime submittedAt
) {
    public static AssignmentSubmissionResponse from(AssignmentSubmission s) {
        return new AssignmentSubmissionResponse(
            s.getId(),
            s.getSubmissionUrl(),
            s.getStudentComments(),
            s.getStatus(),
            s.getMarksObtained(),
            s.getLecturerFeedback(),
            s.getSubmittedAt()
        );
    }
}
