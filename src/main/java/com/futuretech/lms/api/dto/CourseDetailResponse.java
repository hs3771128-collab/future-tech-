package com.futuretech.lms.api.dto;

import com.futuretech.academics.domain.Subject;
import com.futuretech.lms.domain.Assignment;
import com.futuretech.lms.domain.Exam;
import com.futuretech.lms.domain.Lecture;
import com.futuretech.lms.domain.Quiz;
import java.util.List;
import java.util.UUID;

public record CourseDetailResponse(
    UUID id,
    String subjectCode,
    String subjectName,
    int creditHours,
    int semesterNumber,
    String lecturerName,
    List<LectureSummaryResponse> lectures,
    List<AssignmentSummaryResponse> assignments,
    List<QuizSummaryResponse> quizzes,
    List<ExamSummaryResponse> exams
) {
    public static CourseDetailResponse from(
            Subject subject, String lecturerName,
            List<Lecture> lectures, List<Assignment> assignments,
            List<Quiz> quizzes, List<Exam> exams) {
        return new CourseDetailResponse(
            subject.getId(),
            subject.getSubjectCode(),
            subject.getSubjectName(),
            subject.getCreditHours(),
            subject.getSemesterNumber(),
            lecturerName,
            lectures.stream().map(LectureSummaryResponse::from).toList(),
            assignments.stream().map(AssignmentSummaryResponse::from).toList(),
            quizzes.stream().map(QuizSummaryResponse::from).toList(),
            exams.stream().map(ExamSummaryResponse::from).toList()
        );
    }
}
