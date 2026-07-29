package com.futuretech.lms.api.dto;

import com.futuretech.lms.domain.Lecture;
import java.util.UUID;

public record LectureSummaryResponse(
    UUID id,
    String title,
    String description,
    String videoUrl,
    String attachmentUrl,
    int weekNumber,
    int lectureOrder
) {
    public static LectureSummaryResponse from(Lecture lecture) {
        return new LectureSummaryResponse(
            lecture.getId(),
            lecture.getTitle(),
            lecture.getDescription(),
            lecture.getVideoUrl(),
            lecture.getAttachmentUrl(),
            lecture.getWeekNumber(),
            lecture.getLectureOrder()
        );
    }
}
